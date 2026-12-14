package com.loveapp.couple.entitlement.application.port;

/**
 * 다른 모듈(media/date/adreward 등)이 현재 커플의 유효 한도·기능을 조회하는 유일한 진입점.
 * 서버는 매 요청 재검증한다 — 클라이언트 캐시는 최종 권한 결정자가 아니다 (스펙 20.2, 25장).
 */
public interface EntitlementPort {

    Entitlements forCouple(long coupleId);

    record Entitlements(
            String planCode,               // FREE / PREMIUM
            int policyVersion,
            long storageLimitBytes,
            long monthlyUploadLimitBytes,
            long photoMaxBytes,
            int rerollLimit,
            int batchPhotoLimit,
            boolean adsDisabled) {}
}
