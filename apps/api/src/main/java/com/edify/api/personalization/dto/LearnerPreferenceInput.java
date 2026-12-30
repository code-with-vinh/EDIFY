package com.edify.api.personalization.dto;

import java.util.List;

import com.edify.api.personalization.DailyTargetType;
import com.edify.api.personalization.LearnerLevel;
import com.edify.api.personalization.LearningGoal;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record LearnerPreferenceInput(
        @NotNull LearnerLevel level,
        LearningGoal goal,
        List<@NotNull LearningGoal> focusAreas,
        @NotNull DailyTargetType dailyTargetType,
        @Min(1) int dailyTargetValue,
        String timezone
) {
}
