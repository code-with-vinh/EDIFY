package com.edify.api.ranking;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.edify.api.avatar.dto.AvatarEquipmentResponse;
import com.edify.api.ranking.dto.LeaderboardEntryResponse;
import com.edify.api.user.User;

public class LeaderboardMapper {

    private LeaderboardMapper() {
    }

    public static LeaderboardEntryResponse toEntry(
            User user,
            Integer rank,
            int points,
            int completedActivities,
            Integer activeDays,
            Integer streak,
            Instant achievementTime,
            List<AvatarEquipmentResponse> avatarEquipment,
            UUID currentUserId) {
        return new LeaderboardEntryResponse(
                rank,
                user.getId(),
                user.getUsername(),
                user.getAvatarUrl(),
                null,
                points,
                points,
                completedActivities,
                activeDays,
                streak,
                achievementTime,
                avatarEquipment,
                user.getId().equals(currentUserId));
    }
}
