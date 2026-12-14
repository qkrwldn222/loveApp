package com.loveapp.couple.date.application.recommendation;

import com.loveapp.couple.date.infrastructure.mybatis.DateQueryMapper.CategoryHistory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 규칙 기반 추천 엔진 v1 (스펙 11장).
 * - 갈등 조건은 평균으로 뭉개지 않는다: 이동시간·예산은 min, avoid는 합집합 veto (스펙 11.1)
 * - safe/novel 서로 다른 목적함수로 랭킹
 * - 추천 이유는 공동 표현만 — 개인 입력 출처를 노출하지 않는다 (스펙 11.3)
 */
@Component
public class RecommendationEngine {

    public static final String ALGORITHM_VERSION = "rule-v1";

    public record PersonalTaste(Map<String, Double> categorySignals, double noveltySeeking) {}

    public record Input(
            SurveyAnswer surveyA,
            SurveyAnswer surveyB,
            List<CategoryHistory> history,
            PersonalTaste tasteA,
            PersonalTaste tasteB,
            LocalDate today,
            /** 데이트 당일 예보 — 없으면 null (날씨 없이도 추천은 동작). input_snapshot에 포함돼 재현 가능. */
            Weather weather) {}

    public record Weather(int rainProbability, double tempMax) {}

    /** 야외 중심 카테고리 — 비 예보 시 가중치만 낮춘다 (veto 아님, 스펙 11.1의 veto는 비선호 전용). */
    private static final Set<String> OUTDOOR = Set.of("WALK_PARK", "ACTIVITY_SPORT", "CITY_HOT");

    public record Candidate(String pickType, String category, String title, String description,
                            double score, List<String> reasons, SharedConstraints constraints) {}

    public record SharedConstraints(String budget, int maxTravelMinutes, int durationHours) {}

    public record Result(Candidate safe, Candidate novel) {}

    /** 안정픽 + 새로운픽 정확히 2개 (스펙 4.5). 후보 부족 시 null 필드 가능 — 호출자가 실패 처리. */
    public Result recommend(Input in) {
        SharedConstraints shared = mergeConstraints(in.surveyA(), in.surveyB());
        Set<String> veto = new HashSet<>(in.surveyA().avoidOrEmpty());
        veto.addAll(in.surveyB().avoidOrEmpty());   // 절대 비선호는 항상 veto (스펙 11.1)

        Map<String, CategoryHistory> historyByCat = in.history().stream()
                .collect(Collectors.toMap(CategoryHistory::getCategory, h -> h));

        List<Scored> pool = new ArrayList<>();
        for (DateCatalog.Entry e : DateCatalog.ENTRIES) {
            if (veto.contains(e.category())) continue;
            if (!passesHardConstraints(e, in.surveyA(), in.surveyB(), shared)) continue;
            pool.add(score(e, in, historyByCat, shared));
        }
        if (pool.isEmpty()) return new Result(null, null);

        Scored safe = pool.stream().max(Comparator.comparingDouble(s -> s.safeScore)).orElseThrow();
        Scored novel = pool.stream()
                .filter(s -> !s.entry.category().equals(safe.entry.category()))
                .max(Comparator.comparingDouble(s -> s.novelScore))
                .orElse(null);

        return new Result(
                toCandidate("SAFE", safe, safe.safeScore, shared, historyByCat, in),
                novel == null ? null : toCandidate("NOVEL", novel, novel.novelScore, shared, historyByCat, in));
    }

    /** 절충안 (스펙 4.6): 이미 제시한 카테고리를 제외한 최고 safe 점수 1개. */
    public Candidate compromise(Input in, Set<String> excludeCategories) {
        SharedConstraints shared = mergeConstraints(in.surveyA(), in.surveyB());
        Set<String> veto = new HashSet<>(in.surveyA().avoidOrEmpty());
        veto.addAll(in.surveyB().avoidOrEmpty());
        Map<String, CategoryHistory> historyByCat = in.history().stream()
                .collect(Collectors.toMap(CategoryHistory::getCategory, h -> h));

        return DateCatalog.ENTRIES.stream()
                .filter(e -> !veto.contains(e.category()) && !excludeCategories.contains(e.category()))
                .filter(e -> passesHardConstraints(e, in.surveyA(), in.surveyB(), shared))
                .map(e -> score(e, in, historyByCat, shared))
                .max(Comparator.comparingDouble(s -> s.safeScore))
                .map(s -> {
                    List<String> reasons = new ArrayList<>();
                    reasons.add("두 분의 오늘 조건을 모두 지키면서 새로 골라본 절충안이에요.");
                    reasons.addAll(buildReasons(s, historyByCat).stream().limit(2).toList());
                    return new Candidate("COMPROMISE", s.entry.category(), s.entry.title(),
                            s.entry.description(), s.safeScore, reasons, shared);
                })
                .orElse(null);
    }

    // ── 내부 ─────────────────────────────────────────────

    private record Scored(DateCatalog.Entry entry, double contextFit, double mutualFit,
                          double historySuccess, double feedbackFit, double novelty,
                          double explorationFit, double safeScore, double novelScore) {}

    private SharedConstraints mergeConstraints(SurveyAnswer a, SurveyAnswer b) {
        // 한 명이 30분, 다른 한 명이 2시간이면 30분이 hard constraint (스펙 11.1)
        String budget = SurveyAnswer.budgetRank(a.budget()) <= SurveyAnswer.budgetRank(b.budget())
                ? a.budget() : b.budget();
        return new SharedConstraints(
                budget,
                Math.min(a.maxTravelMinutes(), b.maxTravelMinutes()),
                Math.min(a.durationHours(), b.durationHours()));
    }

    private boolean passesHardConstraints(DateCatalog.Entry e, SurveyAnswer a, SurveyAnswer b,
                                          SharedConstraints shared) {
        // 예산: 공동(min) 예산으로 가능한 코스만
        if (SurveyAnswer.budgetRank(shared.budget()) < e.minBudgetRank()) return false;
        // 에너지: 더 낮은 쪽 에너지를 존중 (스펙 11.1 갈등 원칙)
        String minEnergy = SurveyAnswer.energyRank(a.energy()) <= SurveyAnswer.energyRank(b.energy())
                ? a.energy() : b.energy();
        return e.energyLevels().contains(minEnergy);
    }

    private Scored score(DateCatalog.Entry e, Input in,
                         Map<String, CategoryHistory> history, SharedConstraints shared) {
        SurveyAnswer a = in.surveyA(), b = in.surveyB();

        double contextFit = (e.moods().contains(a.mood()) ? 0.5 : 0.15)
                + (e.moods().contains(b.mood()) ? 0.5 : 0.15);
        contextFit = Math.min(1.0, contextFit);

        boolean inA = a.categoriesOrEmpty().contains(e.category());
        boolean inB = b.categoriesOrEmpty().contains(e.category());
        double mutualFit = inA && inB ? 1.0 : (inA || inB ? 0.55 : 0.2);

        CategoryHistory h = history.get(e.category());
        double feedbackFit = personalFit(in.tasteA(), e.category()) * 0.5
                + personalFit(in.tasteB(), e.category()) * 0.5;
        double historySuccess = h == null ? 0.5 : Math.min(1.0, 0.6 + feedbackFit * 0.4);

        double novelty;
        if (h == null) {
            novelty = 1.0;                                        // 아직 해보지 않은 후보
        } else {
            long daysSince = h.getLastDoneOn() == null ? 999
                    : in.today().toEpochDay() - h.getLastDoneOn().toEpochDay();
            novelty = daysSince > 60 ? 0.7 : 0.2;                 // 최근 반복엔 penalty (스펙 11.1)
        }

        double explorationFit = (explorationValue(a.preferFamiliar())
                + explorationValue(b.preferFamiliar())) / 2.0;

        double safeScore = contextFit * 0.40 + mutualFit * 0.30
                + historySuccess * 0.20 + feedbackFit * 0.10;     // 스펙 11.1 예시식
        double novelScore = contextFit * 0.35 + mutualFit * 0.25
                + novelty * 0.25 + explorationFit * 0.15;

        // 날씨 가중치: 비 예보(60%↑)면 야외는 낮추고 실내는 살짝 올린다 — veto가 아니라 가중치만
        if (in.weather() != null && in.weather().rainProbability() >= 60) {
            double adj = OUTDOOR.contains(e.category()) ? -0.35 : 0.1;
            safeScore += adj;
            novelScore += adj;
        }

        return new Scored(e, contextFit, mutualFit, historySuccess, feedbackFit,
                novelty, explorationFit, safeScore, novelScore);
    }

    private double personalFit(PersonalTaste taste, String category) {
        Double v = taste.categorySignals().get("CAT_" + category);
        return v == null ? 0.5 : (v + 1.0) / 2.0;   // -1~1 → 0~1
    }

    private double explorationValue(String preferFamiliar) {
        return switch (preferFamiliar) {
            case "NEW" -> 1.0;
            case "FAMILIAR" -> 0.2;
            default -> 0.6;
        };
    }

    private Candidate toCandidate(String pickType, Scored s, double score,
                                  SharedConstraints shared, Map<String, CategoryHistory> history,
                                  Input in) {
        List<String> reasons = new ArrayList<>(buildReasons(s, history));
        if (in.weather() != null && in.weather().rainProbability() >= 60
                && !OUTDOOR.contains(s.entry.category())) {
            reasons.add("그날 비 예보가 있어 실내 위주로 골랐어요 ☔");
        }
        return new Candidate(pickType, s.entry.category(), s.entry.title(), s.entry.description(),
                score, reasons, shared);
    }

    /** 점수 기여도가 높은 근거만, 공동 결과로 표현한다 (스펙 11.3). */
    private List<String> buildReasons(Scored s, Map<String, CategoryHistory> history) {
        List<String> reasons = new ArrayList<>();
        if (s.mutualFit >= 1.0) reasons.add("두 분이 함께 좋아할 가능성이 높은 활동이에요.");
        if (s.contextFit >= 0.8) reasons.add("오늘 선택한 분위기와 에너지에 잘 맞아요.");
        CategoryHistory h = history.get(s.entry.category());
        if (h == null) reasons.add("아직 함께 해보지 않은 새로운 스타일이에요.");
        else if (s.novelty >= 0.7) reasons.add("최근에는 이 스타일의 데이트를 하지 않았어요.");
        else if (s.historySuccess >= 0.7) reasons.add("전에도 두 분에게 잘 맞았던 스타일이에요.");
        if (reasons.isEmpty()) reasons.add("오늘의 예산과 이동 범위 안에서 즐기기 좋아요.");
        return reasons.stream().limit(3).toList();
    }
}
