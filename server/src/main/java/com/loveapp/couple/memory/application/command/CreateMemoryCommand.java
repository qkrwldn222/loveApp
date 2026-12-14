package com.loveapp.couple.memory.application.command;

import java.time.LocalDate;
import java.util.List;

public record CreateMemoryCommand(
        long requesterId,
        String title,
        LocalDate occurredOn,
        String caption,
        List<Long> assetIds,
        List<String> placeNames,
        Long dailyPhotoAssetId,
        List<PlaceInput> places,     // 검색으로 선택한 장소 (좌표 포함)
        Long eventId,                // 캘린더 약속에서 기록으로 전환된 경우
        Integer myRating) {          // 개인 평가 1~5 — 비공개, 추천 학습용

    public record PlaceInput(String name, Double lat, Double lng,
                             String provider, String providerPlaceId,
                             String categoryLabel, String dateCategory) {}

    /** 하위호환 생성자 (테스트·기존 호출부). */
    public CreateMemoryCommand(long requesterId, String title, LocalDate occurredOn, String caption,
                               List<Long> assetIds, List<String> placeNames, Long dailyPhotoAssetId) {
        this(requesterId, title, occurredOn, caption, assetIds, placeNames, dailyPhotoAssetId,
             null, null, null);
    }
}
