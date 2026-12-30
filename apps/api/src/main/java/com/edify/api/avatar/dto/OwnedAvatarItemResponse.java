package com.edify.api.avatar.dto;

import java.time.Instant;

public record OwnedAvatarItemResponse(
        Long id,
        AvatarItemResponse item,
        int purchasePrice,
        Instant purchasedAt
) {
}
