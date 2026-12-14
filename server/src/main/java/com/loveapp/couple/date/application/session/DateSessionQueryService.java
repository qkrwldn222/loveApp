package com.loveapp.couple.date.application.session;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.loveapp.couple.common.error.ApiException;
import com.loveapp.couple.common.error.ErrorCode;
import com.loveapp.couple.couple.application.port.CoupleAccessPort;
import com.loveapp.couple.date.domain.*;
import com.loveapp.couple.date.infrastructure.mybatis.DateQueryMapper;
import com.loveapp.couple.date.application.recommendation.DateCatalog;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * date 조회. 응답 DTO에 partnerAnswer/partnerVote/partnerFeedback/개인 점수 필드를 만들지 않는다 (스펙 10.3).
 * 상대 상태는 세션 status("응답 대기 중")로만 유추된다 — 문항별 진행률 비공개 (스펙 4.3).
 */
@Service
public class DateSessionQueryService {

    private final DateSessionRepository sessionRepository;
    private final DateSurveyRepository surveyRepository;
    private final RecommendationRunRepository runRepository;
    private final DateCandidateRepository candidateRepository;
    private final DateVoteRepository voteRepository;
    private final DatePlanRepository planRepository;
    private final RecommendationFeedbackRepository feedbackRepository;
    private final DateQueryMapper dateQueryMapper;
    private final CoupleAccessPort coupleAccessPort;
    private final com.loveapp.couple.question.application.port.PreferenceSignalPort preferenceSignalPort;
    private final ObjectMapper objectMapper;

    public DateSessionQueryService(DateSessionRepository sessionRepository,
                                   DateSurveyRepository surveyRepository,
                                   RecommendationRunRepository runRepository,
                                   DateCandidateRepository candidateRepository,
                                   DateVoteRepository voteRepository,
                                   DatePlanRepository planRepository,
                                   RecommendationFeedbackRepository feedbackRepository,
                                   DateQueryMapper dateQueryMapper,
                                   CoupleAccessPort coupleAccessPort,
                                   com.loveapp.couple.question.application.port.PreferenceSignalPort preferenceSignalPort,
                                   ObjectMapper objectMapper) {
        this.sessionRepository = sessionRepository;
        this.surveyRepository = surveyRepository;
        this.runRepository = runRepository;
        this.candidateRepository = candidateRepository;
        this.voteRepository = voteRepository;
        this.planRepository = planRepository;
        this.feedbackRepository = feedbackRepository;
        this.dateQueryMapper = dateQueryMapper;
        this.coupleAccessPort = coupleAccessPort;
        this.preferenceSignalPort = preferenceSignalPort;
        this.objectMapper = objectMapper;
    }

    public record SessionView(long sessionId, String status, LocalDate scheduledFor, String timeSlot,
                              int rerollCount, boolean mySurveySubmitted, String myVote, Long planId) {}

    public record StopView(String name, String address, Double lat, Double lng,
                           String categoryLabel, boolean visitedBefore) {}

    public record CandidateView(String pickType, String category, String title, String description,
                                List<String> reasons, Map<String, Object> constraints,
                                List<StopView> stops) {}

    public record RecommendationsView(int runVersion, List<CandidateView> candidates, String myVote) {}

    public record PlanView(long planId, String status, LocalDate scheduledFor,
                           CandidateView selected, boolean myFeedbackSubmitted) {}

    public record DnaItem(String category, String title) {}

    /** 긍정적 공동 항목만 (스펙 6장: Our Date DNA). 평균·분포·개인값은 노출하지 않는다. */
    public record DnaView(List<DnaItem> loveTogether, List<DnaItem> tryNext) {}

    @Transactional(readOnly = true)
    public SessionView getActiveSession(long userId) {
        long coupleId = requireCoupleId(userId);
        DateSession session = sessionRepository.findActiveByCoupleId(coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "no active session"));
        return toView(session, userId);
    }

    @Transactional(readOnly = true)
    public SessionView getSession(long userId, long sessionId) {
        long coupleId = requireCoupleId(userId);
        DateSession session = sessionRepository.findByIdAndCoupleId(sessionId, coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "session not found"));
        return toView(session, userId);
    }

    @Transactional(readOnly = true)
    public RecommendationsView getRecommendations(long userId, long sessionId) {
        long coupleId = requireCoupleId(userId);
        DateSession session = sessionRepository.findByIdAndCoupleId(sessionId, coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "session not found"));
        RecommendationRun run = runRepository.findTopBySessionIdOrderByVersionDesc(session.getId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "추천이 아직 준비되지 않았어요"));

        List<CandidateView> candidates = candidateRepository.findByRunIdOrderById(run.getId()).stream()
                .map(this::toCandidateView)
                .toList();
        String myVote = voteRepository.findByRunIdAndUserId(run.getId(), userId)
                .map(DateVote::getVoteType).orElse(null);
        return new RecommendationsView(run.getVersion(), candidates, myVote);
    }

    @Transactional(readOnly = true)
    public PlanView getPlan(long userId, long planId) {
        long coupleId = requireCoupleId(userId);
        DatePlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "plan not found"));
        sessionRepository.findByIdAndCoupleId(plan.getSessionId(), coupleId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "plan not found"));

        DateCandidate selected = candidateRepository.findById(plan.getSelectedCandidateId()).orElseThrow();
        boolean myFeedback = feedbackRepository.findByPlanIdAndUserId(plan.getId(), userId).isPresent();
        return new PlanView(plan.getId(), plan.getStatus(), plan.getScheduledFor(),
                toCandidateView(selected), myFeedback);
    }

    /** 둘 다 이 세기 이상 같은 방향이어야 "우리 취향"으로 인정한다. */
    private static final double DNA_THRESHOLD = 0.25;

    private static final Map<String, String> DNA_POSITIVE = Map.ofEntries(
            Map.entry("WAIT_TOLERANCE", "맛집 웨이팅쯤은 거뜬한 우리"),
            Map.entry("ACTIVITY_LEVEL", "몸을 움직이는 활동적인 데이트"),
            Map.entry("NOVELTY_SEEKING", "새로운 곳 탐험"),
            Map.entry("CROWD_TOLERANCE", "북적이는 핫플의 에너지"),
            Map.entry("BUDGET_STYLE", "특별한 날엔 아낌없이"));

    private static final Map<String, String> DNA_NEGATIVE = Map.ofEntries(
            Map.entry("WAIT_TOLERANCE", "기다림 없는 여유로운 동선"),
            Map.entry("ACTIVITY_LEVEL", "앉아서 즐기는 잔잔한 시간"),
            Map.entry("NOVELTY_SEEKING", "익숙한 단골집의 편안함"),
            Map.entry("CROWD_TOLERANCE", "한적한 우리만의 아지트"),
            Map.entry("BUDGET_STYLE", "가성비 있게 자주 만나기"));

    @Transactional(readOnly = true)
    public DnaView getDna(long userId) {
        long coupleId = requireCoupleId(userId);
        Map<String, DateCatalog.Entry> catalog = DateCatalog.ENTRIES.stream()
                .collect(Collectors.toMap(DateCatalog.Entry::category, e -> e));

        // "둘 다 같은 방향"인 차원만 긍정 문구로 — 개인 귀속·점수는 응답에 담지 않는다 (스펙 13.1)
        List<DnaItem> love = new ArrayList<>();
        for (var agg : preferenceSignalPort.findCoupleDimensionAggregates(coupleId)) {
            if (agg.userCount() < 2) continue;
            String dim = agg.dimension();
            if (agg.minAvg() >= DNA_THRESHOLD) {
                if (dim.startsWith("CAT_")) {
                    String cat = dim.substring(4);
                    love.add(new DnaItem(cat,
                            catalog.containsKey(cat) ? catalog.get(cat).title() : cat));
                } else if (DNA_POSITIVE.containsKey(dim)) {
                    love.add(new DnaItem(dim, DNA_POSITIVE.get(dim)));
                }
            } else if (agg.maxAvg() <= -DNA_THRESHOLD && DNA_NEGATIVE.containsKey(dim)) {
                love.add(new DnaItem(dim, DNA_NEGATIVE.get(dim)));
            }
        }
        love = love.stream().limit(5).toList();

        // 아직 해보지 않은 후보 (스펙 4.5)
        Set<String> done = dateQueryMapper
                .findCompletedCategoryHistory(coupleId, LocalDate.now().minusDays(365)).stream()
                .map(DateQueryMapper.CategoryHistory::getCategory)
                .collect(Collectors.toSet());
        Set<String> loved = love.stream().map(DnaItem::category).collect(Collectors.toSet());
        List<DnaItem> tryNext = DateCatalog.ENTRIES.stream()
                .filter(e -> !done.contains(e.category()) && !loved.contains(e.category()))
                .limit(2)
                .map(e -> new DnaItem(e.category(), e.title()))
                .toList();

        return new DnaView(love, tryNext);
    }

    // ── 내부 ─────────────────────────────────────────────

    private SessionView toView(DateSession session, long userId) {
        boolean mySubmitted = surveyRepository.findBySessionIdAndUserId(session.getId(), userId)
                .map(DateSurvey::isSubmitted).orElse(false);
        String myVote = runRepository.findTopBySessionIdOrderByVersionDesc(session.getId())
                .flatMap(run -> voteRepository.findByRunIdAndUserId(run.getId(), userId))
                .map(DateVote::getVoteType).orElse(null);
        Long planId = planRepository.findBySessionId(session.getId()).map(DatePlan::getId).orElse(null);
        return new SessionView(session.getId(), session.getStatus(), session.getScheduledFor(),
                session.getTimeSlot(), session.getRerollCount(), mySubmitted, myVote, planId);
    }

    private CandidateView toCandidateView(DateCandidate c) {
        return new CandidateView(c.getPickType(), c.getCategory(), c.getTitle(), c.getDescription(),
                parseList(c.getReasonJson()), parseMap(c.getConstraintsJson()),
                parseStops(c.getStopsJson()));
    }

    private List<StopView> parseStops(String json) {
        if (json == null) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<String> parseList(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private Map<String, Object> parseMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private long requireCoupleId(long userId) {
        return coupleAccessPort.findActiveCoupleId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NO_ACTIVE_COUPLE, "no active couple"));
    }
}
