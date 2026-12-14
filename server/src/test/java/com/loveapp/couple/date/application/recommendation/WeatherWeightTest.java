package com.loveapp.couple.date.application.recommendation;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class WeatherWeightTest {

    private final RecommendationEngine engine = new RecommendationEngine();

    private RecommendationEngine.Input input(RecommendationEngine.Weather weather) {
        // 양쪽 다 야외 선호(공원 산책)로 맞춰 야외가 이기는 조건을 만든 뒤 날씨만 바꾼다
        SurveyAnswer survey = new SurveyAnswer("MID", "PUBLIC", 60, 4, "MID", "CALM",
                List.of("WALK_PARK"), "ANY", List.of());
        var taste = new RecommendationEngine.PersonalTaste(Map.of(), 0.0);
        return new RecommendationEngine.Input(survey, survey, List.of(), taste, taste,
                LocalDate.now(), weather);
    }

    @Test
    void 맑으면_양쪽이_원한_야외가_안정픽이다() {
        var result = engine.recommend(input(new RecommendationEngine.Weather(0, 25)));
        assertThat(result.safe().category()).isEqualTo("WALK_PARK");
    }

    @Test
    void 비_예보면_야외가_밀리고_실내_이유가_붙는다() {
        var result = engine.recommend(input(new RecommendationEngine.Weather(80, 22)));
        assertThat(result.safe().category()).isNotEqualTo("WALK_PARK");
        assertThat(result.safe().reasons()).anyMatch(r -> r.contains("비 예보"));
    }

    @Test
    void 날씨가_없어도_추천은_동작한다() {
        var result = engine.recommend(input(null));
        assertThat(result.safe()).isNotNull();
    }
}
