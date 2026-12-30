package com.edify.api.placement.dto;

import java.util.List;

import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.PlacementQuestionType;
import com.edify.api.placement.PlacementSkill;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record PlacementQuestionInput(
        @NotBlank String id,
        @NotNull PlacementSkill skill,
        @NotNull LearnerLevel level,
        @NotNull PlacementQuestionType type,
        String passageId,
        String audioId,
        @NotBlank String question,
        @NotEmpty List<@NotBlank String> options,
        @NotBlank String answer,
        @NotBlank String explanation,
        @Min(1) @Max(6) int difficulty,
        List<String> tags,
        @Min(1) int estimatedTimeSec) {
}
