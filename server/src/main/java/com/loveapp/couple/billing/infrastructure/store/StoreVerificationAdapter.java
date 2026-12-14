package com.loveapp.couple.billing.infrastructure.store;

import com.loveapp.couple.billing.application.port.StoreVerificationPort;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * 스토어 검증 어댑터.
 * - DEV: local 프로파일 전용 가짜 검증 — "dev-ok"로 시작하는 토큰만 승인, 30일 유효.
 * - IOS/ANDROID: TODO — App Store Server API / Play Developer API 연동 (스토어 계정 필요).
 */
@Component
public class StoreVerificationAdapter implements StoreVerificationPort {

    private final boolean devAllowed;

    public StoreVerificationAdapter(Environment environment) {
        this.devAllowed = environment.matchesProfiles("local", "test-billing");
    }

    @Override
    public VerifiedPurchase verify(String platform, String purchaseToken) {
        if ("DEV".equals(platform)) {
            if (!devAllowed || purchaseToken == null || !purchaseToken.startsWith("dev-ok")) {
                throw new ApiException(ErrorCode.INVALID_REQUEST, "invalid purchase token");
            }
            // 같은 토큰은 같은 거래로 귀속 — 재귀속 차단 테스트를 위해 토큰을 거래 ID로 쓴다
            String txnId = "dev-" + UUID.nameUUIDFromBytes(purchaseToken.getBytes());
            return new VerifiedPurchase(txnId, "ACTIVE", OffsetDateTime.now().plusDays(30), true);
        }
        // TODO(출시 전): 실제 스토어 서버 검증 구현 (스펙 21.1)
        throw new ApiException(ErrorCode.INVALID_REQUEST, "store verification not configured for " + platform);
    }
}
