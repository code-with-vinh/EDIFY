package com.edify.api.placement.dto;

import com.edify.api.personalization.LearnerLevel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PlacementPassageInput(
        @NotBlank String id,
        @NotNull LearnerLevel level,
        @NotBlank String title,
        @NotBlank String content,
        String source) {
}
