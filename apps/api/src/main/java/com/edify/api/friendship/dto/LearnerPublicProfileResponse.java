package com.edify.api.friendship.dto;

import java.util.UUID;

import com.edify.api.friendship.FriendshipStatus;
import com.edify.api.user.User;

public record LearnerPublicProfileResponse(
        UUID userId,
        String displayName,
        String username,
        String avatarUrl,
        String level,
        String learningSummary,
        FriendshipStatus relationshipStatus
) {
    public static LearnerPublicProfileResponse from(User user, FriendshipStatus relationshipStatus) {
        return new LearnerPublicProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getUsername(),
                user.getAvatarUrl(),
                null,
                null,
                relationshipStatus);
    }
}
