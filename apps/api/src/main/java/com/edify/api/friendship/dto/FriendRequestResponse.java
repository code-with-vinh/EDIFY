package com.edify.api.friendship.dto;

import java.time.Instant;

import com.edify.api.friendship.Friendship;
import com.edify.api.friendship.FriendshipStatus;

public record FriendRequestResponse(
        Long id,
        LearnerPublicProfileResponse requester,
        LearnerPublicProfileResponse receiver,
        FriendshipStatus status,
        Instant requestedAt,
        Instant respondedAt,
        Instant removedAt
) {
    public static FriendRequestResponse from(Friendship friendship) {
        return new FriendRequestResponse(
                friendship.getId(),
                LearnerPublicProfileResponse.from(friendship.getRequester(), friendship.getStatus()),
                LearnerPublicProfileResponse.from(friendship.getReceiver(), friendship.getStatus()),
                friendship.getStatus(),
                friendship.getRequestedAt(),
                friendship.getRespondedAt(),
                friendship.getRemovedAt());
    }
}
