package com.edify.api.ranking.dto;

import java.time.LocalDate;
import java.util.List;

import com.edify.api.ranking.LeaderboardScope;
import com.edify.api.ranking.RankingPeriod;

public record LeaderboardResponse(
        LeaderboardScope scope,
        RankingPeriod period,
        LocalDate periodKey,
        String timezone,
        List<LeaderboardEntryResponse> entries,
        LeaderboardEntryResponse currentStudent,
        boolean hasFriends
) {
}
