package com.edify.api.ranking.dto;

import java.time.Instant;

import com.edify.api.ranking.RankingActivityType;

public record RankingActivityResponse(
        RankingActivityType activityType,
        int points,
        int earnedNonLa,
        String sourceTitle,
        Instant occurredAt
) {
}
