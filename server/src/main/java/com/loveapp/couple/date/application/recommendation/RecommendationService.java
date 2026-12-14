package com.loveapp.couple.date.application.recommendation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loveapp.couple.date.domain.*;
import com.loveapp.couple.date.infrastructure.mybatis.DateQueryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 추천 실행 orchestration: 설문 파싱 → 특징 추출 → 엔진 → run/candidates 저장.
 * 모든 실행에 algorithm_version과 input_snapshot을 남긴다 (스펙 9.2).
 */
@Service
public class RecommendationService {

    private final DateSurveyRepository surveyRepository;
    private final RecommendationRunRepository runRepository;
    private final DateCandidateRepository candidateRepository;
    private final DateQueryMapper dateQueryMapper;
    private final RecommendationEngine engine;
    private final CourseBuilder courseBuilder;
    private final com.loveapp.couple.memory.application.port.PlaceSearchPort placeSearchPort;
    private final com.loveapp.couple.date.application.port.WeatherPort weatherPort;
    private final ObjectMapper objectMapper;

    public RecommendationService(DateSurveyRepository surveyRepository,
                                 RecommendationRunRepository runRepository,
                                 DateCandidateRepository candidateRepository,
                                 DateQueryMapper dateQueryMapper,
                                 RecommendationEngine engine,
                                 CourseBuilder courseBuilder,
                                 com.loveapp.couple.memory.application.port.PlaceSearchPort placeSearchPort,
                                 com.loveapp.couple.date.application.port.WeatherPort weatherPort,
                                 ObjectMapper objectMapper) {
        this.surveyRepository = surveyRepository;
        this.runRepository = runRepository;
        this.candidateRepository = candidateRepository;
        this.dateQueryMapper = dateQueryMapper;
        this.engine = engine;
        this.courseBuilder = courseBuilder;
        this.placeSearchPort = placeSearchPort;
        this.weatherPort = weatherPort;
        this.objectMapper = objectMapper;
    }

    /** 안정픽+새로운픽 run 생성. excludeCategories로 reroll 시 신선도를 확보한다. */
    @Transactional(propagation = Propagation.REQUIRED)
    public RecommendationRun generate(DateSession session, Set<String> excludeCategories) {
        RecommendationEngine.Input input = buildInput(session);

        // reroll: 직전 후보 카테고리를 avoid에 합류시켜 재생성 (양쪽 투표는 새 run으로 자동 초기화)
        if (!excludeCategories.isEmpty()) {
            SurveyAnswer a = input.surveyA();
            List<String> avoid = new ArrayList<>(a.avoidOrEmpty());
            avoid.addAll(excludeCategories);
            input = new RecommendationEngine.Input(
                    new SurveyAnswer(a.budget(), a.transport(), a.maxTravelMinutes(), a.durationHours(),
                            a.energy(), a.mood(), a.categories(), a.preferFamiliar(), avoid),
                    input.surveyB(), input.history(), input.tasteA(), input.tasteB(), input.today(),
                    input.weather());
        }

        RecommendationEngine.Result result = engine.recommend(input);
        if (result.safe() == null) {
            throw new IllegalStateException("no candidates");   // 호출자가 RECOMMENDATION_FAILED 처리
        }

        RecommendationRun run = saveRun(session, input);
        saveCandidate(run, session, result.safe());
        if (result.novel() != null) saveCandidate(run, session, result.novel());
        return run;
    }

    /** 절충안 run (스펙 4.6): 이미 제시된 카테고리 제외, 후보 1개. 없으면 null. */
    @Transactional(propagation = Propagation.REQUIRED)
    public RecommendationRun generateCompromise(DateSession session, Set<String> excludeCategories) {
        RecommendationEngine.Input input = buildInput(session);
        RecommendationEngine.Candidate compromise = engine.compromise(input, excludeCategories);
        if (compromise == null) return null;

        RecommendationRun run = saveRun(session, input);
        saveCandidate(run, session, compromise);
        return run;
    }

    private RecommendationEngine.Input buildInput(DateSession session) {
        List<DateSurvey> surveys = surveyRepository.findBySessionId(session.getId());
        if (surveys.size() != 2) throw new IllegalStateException("both surveys required");

        SurveyAnswer a = parse(surveys.get(0).getAnswerJson());
        SurveyAnswer b = parse(surveys.get(1).getAnswerJson());

        LocalDate today = LocalDate.now();
        var history = dateQueryMapper.findCompletedCategoryHistory(session.getCoupleId(), today.minusDays(180));
        var tasteA = loadTaste(surveys.get(0).getUserId(), today);
        var tasteB = loadTaste(surveys.get(1).getUserId(), today);

        return new RecommendationEngine.Input(a, b, history, tasteA, tasteB, today,
                lookupWeather(session));
    }

    /**
     * 데이트 당일·만날 동네 예보. 동네 좌표는 장소 검색 첫 결과에서 얻는다.
     * 어떤 실패도 추천을 막지 않는다 — null이면 날씨 가중치 없이 진행.
     */
    private RecommendationEngine.Weather lookupWeather(DateSession session) {
        try {
            if (session.getLocationContext() == null || session.getLocationContext().isBlank()) return null;
            var results = placeSearchPort.search(session.getLocationContext());
            if (results.isEmpty()) return null;
            var first = results.get(0);
            if (first.lat() == null || first.lng() == null) return null;
            return weatherPort.forecast(first.lat(), first.lng(), session.getScheduledFor())
                    .map(f -> new RecommendationEngine.Weather(f.rainProbability(), f.tempMax()))
                    .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }

    private RecommendationEngine.PersonalTaste loadTaste(long userId, LocalDate today) {
        Map<String, Double> signals = dateQueryMapper.findPersonalSignals(userId, today.minusDays(180)).stream()
                .collect(Collectors.toMap(
                        DateQueryMapper.DimensionSignal::getDimension,
                        DateQueryMapper.DimensionSignal::getAvgValue));
        double noveltySeeking = signals.getOrDefault("NOVELTY_SEEKING", 0.0);
        return new RecommendationEngine.PersonalTaste(signals, noveltySeeking);
    }

    private RecommendationRun saveRun(DateSession session, RecommendationEngine.Input input) {
        int version = runRepository.findTopBySessionIdOrderByVersionDesc(session.getId())
                .map(r -> r.getVersion() + 1).orElse(1);
        return runRepository.save(new RecommendationRun(
                session.getId(), version, RecommendationEngine.ALGORITHM_VERSION, toJson(input)));
    }

    private void saveCandidate(RecommendationRun run, DateSession session,
                               RecommendationEngine.Candidate c) {
        // 실장소 코스: 만날 동네 기준, 방문했던 곳은 ♥ (스펙 4.5)
        var visited = dateQueryMapper.findVisitedPlaces(session.getCoupleId());
        var stops = courseBuilder.build(session.getLocationContext(), c.category(), visited);
        candidateRepository.save(new DateCandidate(run.getId(), c.pickType(), c.category(),
                c.title(), c.description(), c.score(), toJson(c.reasons()), toJson(c.constraints()),
                stops.isEmpty() ? null : toJson(stops)));
    }

    private SurveyAnswer parse(String json) {
        try {
            return objectMapper.readValue(json, SurveyAnswer.class);
        } catch (Exception e) {
            throw new IllegalStateException("survey parse failed", e);
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("serialization failed", e);
        }
    }
}
