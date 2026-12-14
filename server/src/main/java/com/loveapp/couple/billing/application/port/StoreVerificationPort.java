package com.loveapp.couple.billing.application.port;

import java.time.OffsetDateTime;

/**
 * 스토어 서버 검증 (스펙 21.1): 클라이언트 결제 성공 콜백만 믿고 권한을 부여하지 않는다.
 * 운영 어댑터(App Store Server API / Play Developer API)는 스토어 계정 연결 후 구현한다.
 */
public interface StoreVerificationPort {

    /** 유효하지 않은 토큰이면 예외. */
    VerifiedPurchase verify(String platform, String purchaseToken);

    record VerifiedPurchase(
            String originalTransactionId,
            String status,                 // ACTIVE / EXPIRED ...
            OffsetDateTime validUntil,
            boolean autoRenew) {}
}
