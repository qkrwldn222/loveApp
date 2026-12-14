package com.loveapp.couple.date.infrastructure.weather;

import com.loveapp.couple.date.application.port.WeatherPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Open-Meteo (키 불필요·무료) 일별 예보. 16일 이후 날짜는 empty. */
@Component
public class OpenMeteoWeatherAdapter implements WeatherPort {

    private static final Logger log = LoggerFactory.getLogger(OpenMeteoWeatherAdapter.class);

    private final RestClient client = RestClient.builder()
            .baseUrl("https://api.open-meteo.com/v1")
            .build();

    @Override
    @SuppressWarnings("unchecked")
    public Optional<DayForecast> forecast(double lat, double lng, LocalDate date) {
        if (date.isAfter(LocalDate.now().plusDays(15))) return Optional.empty();
        try {
            Map<String, Object> res = client.get()
                    .uri(uri -> uri.path("/forecast")
                            .queryParam("latitude", lat)
                            .queryParam("longitude", lng)
                            .queryParam("daily", "precipitation_probability_max,temperature_2m_max")
                            .queryParam("timezone", "Asia/Seoul")
                            .queryParam("start_date", date.toString())
                            .queryParam("end_date", date.toString())
                            .build())
                    .retrieve()
                    .body(Map.class);
            Map<String, Object> daily = res == null ? null : (Map<String, Object>) res.get("daily");
            if (daily == null) return Optional.empty();
            List<Number> rain = (List<Number>) daily.get("precipitation_probability_max");
            List<Number> temp = (List<Number>) daily.get("temperature_2m_max");
            if (rain == null || rain.isEmpty() || rain.get(0) == null) return Optional.empty();
            return Optional.of(new DayForecast(
                    rain.get(0).intValue(),
                    temp == null || temp.isEmpty() || temp.get(0) == null ? 0 : temp.get(0).doubleValue()));
        } catch (Exception e) {
            log.warn("weather lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
