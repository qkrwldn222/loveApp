package com.loveapp.couple.date.application.port;

import java.time.LocalDate;
import java.util.Optional;

/**
 * 날씨 provider adapter. 조회 실패는 empty — 추천은 날씨 없이도 항상 동작한다.
 * LLM이 아니라 실제 예보 API의 사실만 쓴다 (CLAUDE.md: 사실 생성 금지).
 */
public interface WeatherPort {

    Optional<DayForecast> forecast(double lat, double lng, LocalDate date);

    /** rainProbability: 0~100(%), tempMax: ℃ */
    record DayForecast(int rainProbability, double tempMax) {}
}
