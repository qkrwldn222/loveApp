package com.loveapp.couple.memory.infrastructure.place;

import com.fasterxml.jackson.databind.JsonNode;
import com.loveapp.couple.memory.application.port.PlaceSearchPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * 카카오 로컬 키워드 검색 어댑터.
 * REST 키(app.places.kakao-rest-key)가 없으면 disabled — 앱은 수기 입력으로 동작한다.
 */
@Component
public class KakaoPlaceSearchAdapter implements PlaceSearchPort {

    private static final Logger log = LoggerFactory.getLogger(KakaoPlaceSearchAdapter.class);

    /** category_group_code → 추천 데이트 카테고리 (러프 매핑, 추천 신호용). */
    private static final Map<String, String> CATEGORY_MAP = Map.of(
            "CE7", "CAFE_TOUR",       // 카페
            "FD6", "FOOD_TOUR",       // 음식점
            "CT1", "EXHIBITION",      // 문화시설
            "AT4", "WALK_PARK",       // 관광명소
            "MT1", "CITY_HOT",        // 대형마트
            "AD5", "CITY_HOT");       // 숙박(여행)

    private final String restKey;
    private final RestClient client;

    public KakaoPlaceSearchAdapter(@Value("${app.places.kakao-rest-key:}") String restKey) {
        this.restKey = restKey == null ? "" : restKey.trim();
        this.client = RestClient.builder().baseUrl("https://dapi.kakao.com").build();
    }

    @Override
    public boolean isEnabled() {
        return !restKey.isEmpty();
    }

    @Override
    public List<PlaceResult> search(String query) {
        if (!isEnabled()) return List.of();
        try {
            JsonNode body = client.get()
                    .uri(uri -> uri.path("/v2/local/search/keyword.json")
                            .queryParam("query", query)
                            .queryParam("size", 10)
                            .build())
                    .header("Authorization", "KakaoAK " + restKey)
                    .retrieve()
                    .body(JsonNode.class);
            if (body == null || body.get("documents") == null) return List.of();

            return java.util.stream.StreamSupport
                    .stream(body.get("documents").spliterator(), false)
                    .map(d -> new PlaceResult(
                            "KAKAO",
                            d.path("id").asText(),
                            d.path("place_name").asText(),
                            d.path("road_address_name").asText(d.path("address_name").asText("")),
                            parseDouble(d.path("y").asText(null)),
                            parseDouble(d.path("x").asText(null)),
                            lastSegment(d.path("category_name").asText("")),
                            CATEGORY_MAP.get(d.path("category_group_code").asText(""))))
                    .toList();
        } catch (Exception e) {
            // 검색 실패가 기록 작성을 막지 않는다 — 수기 입력 유지
            log.warn("kakao place search failed: {}", e.getMessage());
            return List.of();
        }
    }

    private Double parseDouble(String value) {
        try {
            return value == null ? null : Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String lastSegment(String categoryName) {
        if (categoryName == null || categoryName.isBlank()) return null;
        String[] parts = categoryName.split(">");
        return parts[parts.length - 1].trim();
    }
}
