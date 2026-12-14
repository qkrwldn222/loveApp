package com.loveapp.couple.media.application.port;

import java.util.List;

/** 다른 모듈(memory 등)이 media 모듈에 접근하는 유일한 진입점. */
public interface MediaAccessPort {

    /**
     * 모든 asset이 해당 couple 소유이며 READY인지 검증한다. 아니면 예외.
     * 반환: assetId → storageKey 목록 (요청 순서 유지).
     */
    List<AssetRef> validateReadyAssets(long coupleId, List<Long> assetIds);

    /** 짧은 만료의 조회 URL 발급 (읽기 모델 표시용). */
    String presignGet(String storageKey);

    /**
     * 더 이상 참조되지 않는 asset을 영구 삭제하고 누적 저장 quota를 회복한다 (스펙 22.3).
     * 참조 여부 판단은 호출자(memory 모듈) 책임. 월 업로드량은 복원하지 않는다 (스펙 22.1).
     * 멱등 — 이미 삭제된 asset은 건너뛴다.
     */
    void deleteAssets(long coupleId, List<Long> assetIds);

    record AssetRef(long assetId, String storageKey) {}
}
