package com.loveapp.couple.billing.application;

import com.loveapp.couple.billing.application.port.BillingAccessPort;
import com.loveapp.couple.billing.application.port.StoreVerificationPort;
import com.loveapp.couple.billing.domain.*;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * 구독 수명주기 (스펙 21).
 * 구매 토큰은 한 앱 계정에만 귀속되고 다른 계정의 복원으로 이전되지 않는다.
 */
@Service
public class BillingCommandService implements BillingAccessPort {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionBeneficiaryRepository beneficiaryRepository;
    private final BillingEventRepository eventRepository;
    private final StoreVerificationPort storeVerification;
    private final CoupleAccessPort coupleAccessPort;

    public BillingCommandService(SubscriptionRepository subscriptionRepository,
                                 SubscriptionBeneficiaryRepository beneficiaryRepository,
                                 BillingEventRepository eventRepository,
                                 StoreVerificationPort storeVerification,
                                 CoupleAccessPort coupleAccessPort) {
        this.subscriptionRepository = subscriptionRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.eventRepository = eventRepository;
        this.storeVerification = storeVerification;
        this.coupleAccessPort = coupleAccessPort;
    }

    public record VerifyCommand(long requesterId, String platform, String purchaseToken) {}

    public record VerifyResult(long subscriptionId, String status, OffsetDateTime validUntil,
                               boolean coupleBenefitAttached) {}

    /**
     * 구매/갱신 검증 (스펙 21.1 4~7단계).
     * 서버가 스토어에서 상태를 검증한 뒤에만 권한을 부여하고, 현재 활성 커플에 혜택을 연결한다.
     */
    @Transactional
    public VerifyResult verify(VerifyCommand cmd) {
        long coupleId = requireCoupleId(cmd.requesterId());
        if (isCoupleActivePremium(coupleId)) {
            throw new ApiException(ErrorCode.CONFLICT, "이미 Premium 혜택이 적용 중이에요");
        }

        var verified = storeVerification.verify(cmd.platform(), cmd.purchaseToken());

        Subscription subscription = subscriptionRepository
                .findByPlatformAndOriginalTransactionId(cmd.platform(), verified.originalTransactionId())
                .map(existing -> {
                    // 영수증 탈취·재귀속 차단 (스펙 21.1)
                    if (!existing.getSubscriberUserId().equals(cmd.requesterId())) {
                        throw new ApiException(ErrorCode.PURCHASE_ACCOUNT_MISMATCH, "purchase account mismatch");
                    }
                    existing.refresh(verified.status(), verified.validUntil(), verified.autoRenew());
                    return existing;
                })
                .orElseGet(() -> subscriptionRepository.save(new Subscription(
                        cmd.requesterId(), cmd.platform(), verified.originalTransactionId(),
                        verified.status(), verified.validUntil())));

        boolean attached = attachToCouple(subscription, coupleId);
        return new VerifyResult(subscription.getId(), subscription.getStatus(),
                subscription.getValidUntil(), attached);
    }

    /** 구매 복원 (스펙 21.1): 본인 귀속 구독만 복원된다. */
    @Transactional
    public VerifyResult restore(VerifyCommand cmd) {
        var verified = storeVerification.verify(cmd.platform(), cmd.purchaseToken());
        Subscription subscription = subscriptionRepository
                .findByPlatformAndOriginalTransactionId(cmd.platform(), verified.originalTransactionId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "subscription not found"));
        if (!subscription.getSubscriberUserId().equals(cmd.requesterId())) {
            // 다른 계정으로 구매한 영수증의 재귀속 요청 — 지원 절차 안내 (스펙 21.1)
            throw new ApiException(ErrorCode.PURCHASE_ACCOUNT_MISMATCH, "purchase account mismatch");
        }
        subscription.refresh(verified.status(), verified.validUntil(), verified.autoRenew());
        long coupleId = requireCoupleId(cmd.requesterId());
        boolean attached = subscription.benefitsActive(OffsetDateTime.now())
                && attachToCouple(subscription, coupleId);
        return new VerifyResult(subscription.getId(), subscription.getStatus(),
                subscription.getValidUntil(), attached);
    }

    /** 새 관계에 본인 유효 구독을 명시적으로 연결 (스펙 21.2, 24.2 beneficiary). */
    @Transactional
    public VerifyResult attachBeneficiary(long requesterId) {
        long coupleId = requireCoupleId(requesterId);
        OffsetDateTime now = OffsetDateTime.now();
        Subscription subscription = subscriptionRepository.findBySubscriberUserId(requesterId).stream()
                .filter(s -> s.benefitsActive(now))
                .findFirst()
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "유효한 구독이 없어요"));
        boolean attached = attachToCouple(subscription, coupleId);
        return new VerifyResult(subscription.getId(), subscription.getStatus(),
                subscription.getValidUntil(), attached);
    }

    /** 스토어 서버 알림 기록 (스펙 21.1) — event_id 멱등, v1은 기록만. TODO: 상태 재조회 트리거. */
    @Transactional
    public void recordWebhookEvent(String provider, String eventId, String payload) {
        if (eventRepository.existsByProviderAndEventId(provider, eventId)) return;
        var event = new BillingEvent(provider, eventId, payload);
        event.markProcessed();
        eventRepository.save(event);
    }

    // ── BillingAccessPort ────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public boolean isCoupleActivePremium(long coupleId) {
        OffsetDateTime now = OffsetDateTime.now();
        return beneficiaryRepository.findByCoupleIdAndEndsAtIsNull(coupleId).stream()
                .anyMatch(b -> subscriptionRepository.findById(b.getSubscriptionId())
                        .map(s -> s.benefitsActive(now))
                        .orElse(false));
    }

    @Override
    @Transactional
    public void detachBeneficiariesByCouple(long coupleId) {
        beneficiaryRepository.findByCoupleIdAndEndsAtIsNull(coupleId)
                .forEach(SubscriptionBeneficiary::detach);
    }

    // ── 내부 ─────────────────────────────────────────────

    /** 구독당 활성 beneficiary 1개 — 기존 연결이 다른 커플이면 교체하지 않고 거절. */
    private boolean attachToCouple(Subscription subscription, long coupleId) {
        var existing = beneficiaryRepository.findBySubscriptionIdAndEndsAtIsNull(subscription.getId());
        if (existing.isPresent()) {
            if (existing.get().getCoupleId().equals(coupleId)) return true;
            throw new ApiException(ErrorCode.CONFLICT,
                    "이 구독은 이미 다른 커플에 연결되어 있어요");
        }
        beneficiaryRepository.save(new SubscriptionBeneficiary(subscription.getId(), coupleId));
        return true;
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }
}
