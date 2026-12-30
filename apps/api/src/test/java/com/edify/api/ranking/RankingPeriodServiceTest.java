package com.edify.api.ranking;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class RankingPeriodServiceTest {

    private final RankingPeriodService periodService = new RankingPeriodService();

    @Test
    void eventDateUsesAsiaHoChiMinhBoundary() {
        assertThat(periodService.eventDate(Instant.parse("2026-05-24T16:59:00Z")))
                .isEqualTo(LocalDate.of(2026, 5, 24));
        assertThat(periodService.eventDate(Instant.parse("2026-05-24T17:00:00Z")))
                .isEqualTo(LocalDate.of(2026, 5, 25));
    }

    @Test
    void weeklyPeriodStartsOnMonday() {
        assertThat(periodService.eventWeek(Instant.parse("2026-05-24T16:59:00Z")))
                .isEqualTo(LocalDate.of(2026, 5, 18));
        assertThat(periodService.eventWeek(Instant.parse("2026-05-24T17:00:00Z")))
                .isEqualTo(LocalDate.of(2026, 5, 25));
    }
}
