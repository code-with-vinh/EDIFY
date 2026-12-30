package com.edify.api.ranking;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.stereotype.Service;

@Service
public class RankingPeriodService {

    public static final ZoneId RANKING_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public LocalDate eventDate(Instant instant) {
        return instant.atZone(RANKING_ZONE).toLocalDate();
    }

    public LocalDate eventWeek(Instant instant) {
        return weekStart(eventDate(instant));
    }

    public LocalDate today() {
        return LocalDate.now(RANKING_ZONE);
    }

    public LocalDate currentWeek() {
        return weekStart(today());
    }

    public LocalDate weekStart(LocalDate date) {
        return date.minusDays(date.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue());
    }
}
