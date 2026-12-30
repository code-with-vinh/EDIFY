package com.edify.api.placement.dto;

import com.edify.api.personalization.LearnerLevel;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PlacementAudioInput(
        @NotBlank String id,
        @NotNull LearnerLevel level,
        @NotBlank String title,
        @NotBlank String audioUrl,
        @NotBlank String transcript,
        String source,
        String credit,
        @Min(1) int durationSec) {
}
