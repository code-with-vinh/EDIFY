package com.edify.api.achievement.dto;

import java.util.List;

public record AchievementsSummaryResponse(
        int unlockedCount,
        int totalCount,
        List<AchievementResponse> achievements,
        List<AchievementResponse> newlyUnlocked
) {
}
