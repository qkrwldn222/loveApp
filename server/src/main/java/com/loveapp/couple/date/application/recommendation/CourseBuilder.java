package com.loveapp.couple.date.application.recommendation;

import com.loveapp.couple.date.infrastructure.mybatis.DateQueryMapper;
import com.loveapp.couple.memory.application.port.PlaceSearchPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 실장소 코스 (스펙 4.5): 만날 동네 + 추천 카테고리로 실제 장소 후보를 붙인다.
 * 방문했던 장소는 ♥로 표시한다 — 안정픽에는 익숙함, 새로운픽에는 새로움의 근거가 된다.
 * LLM이 아니라 장소 검색 provider의 사실 데이터만 사용한다 (스펙 4.4).
 */
@Component
public class CourseBuilder {

    /** 추천 카테고리 → 장소 검색 키워드. */
    private static final Map<String, String> KEYWORDS = Map.of(
            "CAFE_TOUR", "카페",
            "FOOD_TOUR", "맛집",
            "WALK_PARK", "공원",
            "ACTIVITY_SPORT", "볼링장",
            "EXHIBITION", "전시",
            "MOVIE_NIGHT", "영화관",
            "HOME_COOK", "마트",
            "CITY_HOT", "소품샵");

    public record Stop(String name, String address, Double lat, Double lng,
                       String categoryLabel, boolean visitedBefore) {}

    private final PlaceSearchPort placeSearchPort;

    public CourseBuilder(PlaceSearchPort placeSearchPort) {
        this.placeSearchPort = placeSearchPort;
    }

    /**
     * 코스 스톱 최대 3곳. 지역이 없거나 검색이 꺼져 있으면 빈 목록 —
     * 스타일 추천은 그대로 동작한다 (장소는 보강 정보).
     */
    public List<Stop> build(String locationContext, String category,
                            List<DateQueryMapper.VisitedPlaceRow> visitedPlaces) {
        if (locationContext == null || locationContext.isBlank() || !placeSearchPort.isEnabled()) {
            return List.of();
        }
        String keyword = KEYWORDS.getOrDefault(category, "데이트");
        Set<String> visitedIds = visitedPlaces.stream()
                .map(DateQueryMapper.VisitedPlaceRow::getProviderPlaceId)
                .filter(id -> id != null && !id.isBlank())
                .collect(Collectors.toSet());
        Set<String> visitedNames = visitedPlaces.stream()
                .map(v -> normalize(v.getName()))
                .collect(Collectors.toSet());

        return placeSearchPort.search(locationContext.trim() + " " + keyword).stream()
                .limit(3)
                .map(p -> new Stop(p.name(), p.address(), p.lat(), p.lng(), p.categoryLabel(),
                        visitedIds.contains(p.providerPlaceId())
                                || visitedNames.contains(normalize(p.name()))))
                .toList();
    }

    private String normalize(String name) {
        return name == null ? "" : name.replaceAll("\\s+", "").toLowerCase();
    }
}
