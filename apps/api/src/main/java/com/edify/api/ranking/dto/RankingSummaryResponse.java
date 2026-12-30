package com.edify.api.ranking.dto;

import java.util.List;

public record RankingSummaryResponse(
        int todayPoints,
        int todayEarnedNonLa,
        Integer todayGlobalRank,
        Integer todayFriendRank,
        int weeklyPoints,
        int weeklyEarnedNonLa,
        Integer weeklyGlobalRank,
        Integer weeklyFriendRank,
        int currentStreak,
        int totalPoints,
        int totalEarnedNonLa,
        Integer dailyBestRank,
        Integer weeklyBestRank,
        int friendCount,
        int friendRequestCount,
        int level,
        int levelXp,
        int levelXpTarget,
        List<RankingActivityResponse> recentRankingActivity
) {
}
