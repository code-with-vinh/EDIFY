package com.edify.api.friendship.dto;

import java.time.Instant;
import java.util.UUID;

import com.edify.api.friendship.Friendship;
import com.edify.api.friendship.FriendshipStatus;
import com.edify.api.user.User;

public record FriendProfileResponse(
        UUID userId,
        String displayName,
        String username,
        String avatarUrl,
        String level,
        String learningSummary,
        FriendshipStatus relationshipStatus,
        Instant friendsSince
) {
    public static FriendProfileResponse from(User user, Friendship friendship) {
        return new FriendProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getUsername(),
                user.getAvatarUrl(),
                null,
                null,
                FriendshipStatus.ACCEPTED,
                friendship.getRespondedAt() == null ? friendship.getUpdatedAt() : friendship.getRespondedAt());
    }
}
