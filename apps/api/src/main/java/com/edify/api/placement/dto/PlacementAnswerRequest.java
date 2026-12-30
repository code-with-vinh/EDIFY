package com.edify.api.placement.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record PlacementAnswerRequest(
        @NotBlank String questionId,
        @NotBlank String selectedAnswer,
        @Min(0) @Max(3_600_000) int timeSpentMs) {
}
