package com.loveapp.couple.date.application.recommendation;

import java.util.List;

/**
 * 당일 비공개 설문 (스펙 4.3).
 * budget/energy: LOW·MID·HIGH, mood: CALM·ACTIVE·ROMANTIC,
 * preferFamiliar: FAMILIAR·NEW·ANY, categories/avoid: DateCatalog 코드.
 */
public record SurveyAnswer(
        String budget,
        String transport,          // WALK / PUBLIC / CAR
        int maxTravelMinutes,
        int durationHours,
        String energy,
        String mood,
        List<String> categories,   // 관심 카테고리 최대 3개
        String preferFamiliar,
        List<String> avoid) {

    public static int budgetRank(String budget) {
        return switch (budget) {
            case "LOW" -> 0;
            case "MID" -> 1;
            default -> 2;
        };
    }

    public static int energyRank(String energy) {
        return switch (energy) {
            case "LOW" -> 0;
            case "MID" -> 1;
            default -> 2;
        };
    }

    public List<String> categoriesOrEmpty() {
        return categories == null ? List.of() : categories;
    }

    public List<String> avoidOrEmpty() {
        return avoid == null ? List.of() : avoid;
    }
}
