package com.edify.api.achievement.dto;

import java.time.Instant;

public record AchievementResponse(
        String code,
        String title,
        String description,
        String icon,
        String metric,
        int threshold,
        int nonLaReward,
        int currentValue,
        boolean unlocked,
        Instant unlockedAt
) {
}
