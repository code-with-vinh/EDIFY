package com.edify.api.avatar.dto;

import java.time.Instant;

import com.edify.api.avatar.AvatarCategory;
import com.edify.api.avatar.AvatarCollection;
import com.edify.api.avatar.AvatarItemStatus;
import com.edify.api.avatar.AvatarRarity;

public record AvatarItemResponse(
        Long id,
        String name,
        AvatarCategory category,
        AvatarRarity rarity,
        AvatarCollection collection,
        int price,
        String assetUrl,
        String previewUrl,
        AvatarItemStatus status,
        boolean owned,
        boolean equipped,
        Instant createdAt,
        Instant updatedAt
) {
}
