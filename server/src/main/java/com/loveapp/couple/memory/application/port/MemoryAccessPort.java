package com.loveapp.couple.memory.application.port;

import java.time.LocalDate;
import java.util.List;

/** 다른 모듈(film 등)이 memory 모듈 데이터에 접근하는 유일한 진입점. */
public interface MemoryAccessPort {

    /**
     * Film 자동 편집 입력 (스펙 29.1): 허용된 공동 Memory의 사진과 날짜·제목만 제공한다.
     * 개인 메모·설문·피드백은 절대 포함하지 않는다 (스펙 29.3).
     */
    List<FilmSourceAsset> findFilmSourceAssets(long coupleId);

    record FilmSourceAsset(long assetId, long memoryId, String memoryTitle, LocalDate occurredOn) {}
}
