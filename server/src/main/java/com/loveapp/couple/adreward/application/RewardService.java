package com.loveapp.couple.adreward.application;

import com.loveapp.couple.adreward.application.port.RewardCreditPort;
import com.loveapp.couple.adreward.domain.*;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.entitlement.application.port.EntitlementPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * 보상형 광고 (스펙 23).
 * 클라이언트 완료 콜백만으로 지급하지 않는다 — SSV 서명 검증 후에만 GRANTED.
 */
@Service
public class RewardService implements RewardCreditPort {

    private final RewardIntentRepository intentRepository;
    private final RewardTransactionRepository transactionRepository;
    private final CoupleAccessPort coupleAccessPort;
    private final EntitlementPort entitlementPort;
    private final String ssvSecret;

    public RewardService(RewardIntentRepository intentRepository,
                         RewardTransactionRepository transactionRepository,
                         CoupleAccessPort coupleAccessPort,
                         EntitlementPort entitlementPort,
                         @Value("${app.ads.ssv-secret}") String ssvSecret) {
        this.intentRepository = intentRepository;
        this.transactionRepository = transactionRepository;
        this.coupleAccessPort = coupleAccessPort;
        this.entitlementPort = entitlementPort;
        this.ssvSecret = ssvSecret;
    }

    public record AdPolicyView(boolean adsEnabled, List<String> placements,
                               int nativeDailyCap, int rewardedDailyCap) {}

    /** 광고 정책 (스펙 23.1). Premium은 광고를 요청조차 하지 않는다. */
    @Transactional(readOnly = true)
    public AdPolicyView policy(long userId) {
        long coupleId = requireCoupleId(userId);
        boolean adsDisabled = entitlementPort.forCouple(coupleId).adsDisabled();
        if (adsDisabled) {
            return new AdPolicyView(false, List.of(), 0, 0);
        }
        return new AdPolicyView(true,
                List.of("DATE_EXPLORE_NATIVE", "DATE_EXTRA_REROLL_REWARDED"), 3, 2);
    }

    public record CreateIntentResult(long intentId, OffsetDateTime expiresAt) {}

    /** 추가 재생성 보상 intent (스펙 23.3-1). 사용자가 직접 누를 때만 발급된다. */
    @Transactional
    public CreateIntentResult createIntent(long userId, long sessionId, int candidateVersion) {
        long coupleId = requireCoupleId(userId);
        if (entitlementPort.forCouple(coupleId).adsDisabled()) {
            // Premium은 동일 추가 기능을 무광고 제공 — 보상 intent가 필요 없다 (스펙 23.1)
            throw new ApiException(ErrorCode.AD_UNAVAILABLE, "Premium은 광고 없이 추가 추천을 쓸 수 있어요");
        }
        // 보상 재생성은 커플 세션당 1회 (스펙 23.1)
        if (intentRepository.existsBySessionIdAndStateIn(sessionId, List.of("GRANTED", "CONSUMED"))) {
            throw new ApiException(ErrorCode.CONFLICT, "이 세션의 광고 보상은 이미 사용됐어요");
        }
        RewardIntent intent = intentRepository.save(new RewardIntent(
                userId, coupleId, sessionId, candidateVersion,
                OffsetDateTime.now().plusHours(24)));   // 24시간 유효 (스펙 23.3-6)
        return new CreateIntentResult(intent.getId(), intent.getExpiresAt());
    }

    /**
     * SSV 콜백 (스펙 23.3-3~5): 서명·거래 ID 검증, 멱등.
     * 늦게 도착한 정상 이벤트도 intent 유효기간 내면 멱등 처리한다.
     */
    @Transactional
    public Map<String, String> handleSsv(long intentId, String transactionId, String signature) {
        RewardIntent intent = intentRepository.lockById(intentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "reward intent not found"));

        if (!hmac(intentId + ":" + transactionId).equals(signature)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "invalid ssv signature");
        }
        if (transactionRepository.existsByProviderTransactionId(transactionId)) {
            return Map.of("status", "duplicate");   // 이미 지급 — 보상 한 번 (스펙 27장)
        }
        if (intent.isExpired(OffsetDateTime.now())) {
            intent.expire();
            throw new ApiException(ErrorCode.CONFLICT, "reward intent expired");
        }
        if (!intent.isPending()) {
            return Map.of("status", "already-processed");
        }

        // 커플 두 명 동시 시청도 세션 보상 1개 — 부분 unique가 최종 방어선 (스펙 23.3-4)
        intent.grant();
        transactionRepository.save(new RewardTransaction(transactionId, intent.getId()));
        return Map.of("status", "granted");
    }

    // ── RewardCreditPort ─────────────────────────────────

    @Override
    @Transactional
    public boolean consumeCredit(long sessionId) {
        List<RewardIntent> granted = intentRepository.lockGrantedBySession(sessionId);
        OffsetDateTime now = OffsetDateTime.now();
        for (RewardIntent intent : granted) {
            if (!intent.isExpired(now)) {
                intent.consume();
                return true;
            }
            intent.expire();
        }
        return false;
    }

    /** local SSV 서명 — 운영에서는 AdMob 공개키 서명 검증으로 교체한다 (스펙 23.3). */
    public String hmac(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(ssvSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }
}
