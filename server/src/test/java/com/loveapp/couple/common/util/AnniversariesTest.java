package com.loveapp.couple.common.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnniversariesTest {

    private final LocalDate started = LocalDate.of(2026, 1, 1);

    @Test
    void 사귄_첫날이_1일이므로_100일은_시작일_플러스_99일이다() {
        List<Anniversaries.Item> items = Anniversaries.inRange(
                started, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30));
        assertThat(items).extracting(Anniversaries.Item::title).containsExactly("100일 💕");
        assertThat(items.get(0).date()).isEqualTo(LocalDate.of(2026, 4, 10));
    }

    @Test
    void 주년은_시작일과_같은_월일이다() {
        List<Anniversaries.Item> items = Anniversaries.inRange(
                started, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31));
        assertThat(items).extracting(Anniversaries.Item::title).contains("1주년 💍");
        assertThat(items.stream().filter(i -> i.title().equals("1주년 💍")).findFirst().get().date())
                .isEqualTo(LocalDate.of(2027, 1, 1));
    }

    @Test
    void 다음_기념일은_오늘_포함_가장_가까운_것이다() {
        // 2026-04-10 = 100일. 4/9 기준 다음은 100일(D-1), 4/10 기준도 100일(D-0)
        assertThat(Anniversaries.next(started, LocalDate.of(2026, 4, 9)).get().title()).isEqualTo("100일 💕");
        assertThat(Anniversaries.next(started, LocalDate.of(2026, 4, 10)).get().date())
                .isEqualTo(LocalDate.of(2026, 4, 10));
        // 100일 지나면 200일
        assertThat(Anniversaries.next(started, LocalDate.of(2026, 4, 11)).get().title()).isEqualTo("200일 💕");
    }

    @Test
    void 구간에_없으면_빈_목록() {
        assertThat(Anniversaries.inRange(started, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)))
                .isEmpty();
    }
}
