package com.edify.api.friendship.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record SendFriendRequestRequest(
        @NotNull UUID receiverId
) {
}
