package com.edify.api.avatar.dto;

import java.time.Instant;

import com.edify.api.avatar.AvatarCategory;

public record AvatarEquipmentResponse(
        AvatarCategory category,
        AvatarItemResponse item,
        Instant equippedAt
) {
}
