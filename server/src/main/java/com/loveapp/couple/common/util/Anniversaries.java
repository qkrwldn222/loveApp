package com.loveapp.couple.common.util;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 관계 시작일 기준 기념일 계산 (순수 유틸 — 도메인 로직 아님).
 * 사귄 첫날을 1일로 센다(기존 daysTogether 계산과 동일 기준): 100일 = startedOn + 99일.
 * 종류: 100~900일(100 단위), 1000·2000·3000일, N주년.
 */
public final class Anniversaries {

    public record Item(String title, LocalDate date) {}

    private Anniversaries() {}

    /** [from, to] 구간에 들어오는 기념일 목록 (달력 표시용). */
    public static List<Item> inRange(LocalDate startedOn, LocalDate from, LocalDate to) {
        List<Item> out = new ArrayList<>();
        for (Item item : candidates(startedOn, to)) {
            if (!item.date().isBefore(from) && !item.date().isAfter(to)) out.add(item);
        }
        return out;
    }

    /** 오늘 포함 이후 가장 가까운 기념일 (홈 D-day 칩용). */
    public static Optional<Item> next(LocalDate startedOn, LocalDate today) {
        return candidates(startedOn, today.plusYears(1)).stream()
                .filter(i -> !i.date().isBefore(today))
                .min((a, b) -> a.date().compareTo(b.date()));
    }

    private static List<Item> candidates(LocalDate startedOn, LocalDate until) {
        List<Item> out = new ArrayList<>();
        for (int n = 1; n <= 9; n++) {
            addIfNotAfter(out, n * 100 + "일 💕", startedOn.plusDays(n * 100L - 1), until);
        }
        for (int n = 1; n <= 3; n++) {
            addIfNotAfter(out, n * 1000 + "일 💕", startedOn.plusDays(n * 1000L - 1), until);
        }
        long maxYears = ChronoUnit.YEARS.between(startedOn, until) + 1;
        for (long n = 1; n <= maxYears; n++) {
            addIfNotAfter(out, n + "주년 💍", startedOn.plusYears(n), until);
        }
        return out;
    }

    private static void addIfNotAfter(List<Item> out, String title, LocalDate date, LocalDate until) {
        if (!date.isAfter(until)) out.add(new Item(title, date));
    }
}
