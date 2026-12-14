package com.loveapp.couple.date.application.recommendation;

import java.util.List;
import java.util.Set;

/**
 * 데이트 스타일 카탈로그 v1 — 규칙 기반 추천의 후보 풀.
 * 실제 장소 데이터 연동(스펙 4.5 "장소별 영업 상태")은 provider 결정 후 확장한다.
 * LLM이 사실(가격·거리)을 생성하게 하지 않는다 (스펙 4.4).
 */
public final class DateCatalog {

    public record Entry(
            String category,
            String title,
            String description,
            Set<String> energyLevels,   // 허용 에너지
            Set<String> moods,          // 어울리는 분위기
            int minBudgetRank) {}       // 0=LOW, 1=MID, 2=HIGH

    public static final List<Entry> ENTRIES = List.of(
            new Entry("CAFE_TOUR", "감성 카페 투어",
                    "분위기 좋은 카페 두세 곳을 천천히 옮겨 다니며 대화에 집중하는 코스예요.",
                    Set.of("LOW", "MID"), Set.of("CALM", "ROMANTIC"), 0),
            new Entry("FOOD_TOUR", "맛집 탐방",
                    "가고 싶었던 맛집을 중심으로 식사와 디저트를 이어가는 코스예요.",
                    Set.of("LOW", "MID", "HIGH"), Set.of("CALM", "ACTIVE", "ROMANTIC"), 1),
            new Entry("WALK_PARK", "공원 산책과 피크닉",
                    "가까운 공원을 걷고 돗자리에 앉아 여유를 즐기는 코스예요.",
                    Set.of("LOW", "MID"), Set.of("CALM", "ROMANTIC"), 0),
            new Entry("ACTIVITY_SPORT", "액티비티 데이트",
                    "볼링·클라이밍·탁구처럼 몸을 움직이며 함께 웃을 수 있는 코스예요.",
                    Set.of("MID", "HIGH"), Set.of("ACTIVE"), 1),
            new Entry("EXHIBITION", "전시·미술관 데이트",
                    "전시를 보고 느낀 점을 나누며 조용히 걷는 코스예요.",
                    Set.of("LOW", "MID"), Set.of("CALM"), 0),
            new Entry("MOVIE_NIGHT", "영화관 데이트",
                    "보고 싶던 영화를 보고 근처에서 가볍게 식사하는 코스예요.",
                    Set.of("LOW", "MID", "HIGH"), Set.of("CALM", "ROMANTIC"), 0),
            new Entry("HOME_COOK", "홈쿡 데이트",
                    "장을 봐서 함께 요리하고 집에서 편안하게 보내는 코스예요.",
                    Set.of("LOW"), Set.of("CALM", "ROMANTIC"), 0),
            new Entry("CITY_HOT", "핫플 거리 구경",
                    "요즘 뜨는 거리를 걸으며 구경하고 소품샵·팝업을 도는 코스예요.",
                    Set.of("MID", "HIGH"), Set.of("ACTIVE", "ROMANTIC"), 1));

    private DateCatalog() {}
}
