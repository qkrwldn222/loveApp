package com.loveapp.couple.memory.application.port;

import java.util.List;

/**
 * 장소 검색 provider adapter (스펙 12.1 Maps adapter 방침).
 * v1: 카카오 로컬 API. 키가 없으면 disabled — 수기 입력은 항상 가능하다.
 */
public interface PlaceSearchPort {

    boolean isEnabled();

    List<PlaceResult> search(String query);

    record PlaceResult(
            String provider,          // KAKAO
            String providerPlaceId,
            String name,
            String address,
            Double lat,
            Double lng,
            String categoryLabel,     // provider 원본 분류 표시용
            String dateCategory) {}   // 추천 카테고리 매핑 (CAFE_TOUR 등, null 가능)
}
