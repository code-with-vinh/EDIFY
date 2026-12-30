package com.edify.api.avatar.dto;

import com.edify.api.avatar.AvatarCategory;
import com.edify.api.avatar.AvatarCollection;
import com.edify.api.avatar.AvatarRarity;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AvatarItemInput(
        @NotBlank @Size(max = 120) String name,
        @NotNull AvatarCategory category,
        @NotNull AvatarRarity rarity,
        AvatarCollection collection,
        @Min(0) int price
) {
}
