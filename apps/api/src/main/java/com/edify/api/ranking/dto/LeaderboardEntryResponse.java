package com.edify.api.ranking.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.edify.api.avatar.dto.AvatarEquipmentResponse;

public record LeaderboardEntryResponse(
        Integer rankPosition,
        UUID userId,
        String displayName,
        String avatarUrl,
        String level,
        int points,
        int earnedNonLa,
        int completedActivities,
        Integer activeDays,
        Integer streak,
        Instant achievementTime,
        List<AvatarEquipmentResponse> avatarEquipment,
        boolean currentStudent
) {
}
