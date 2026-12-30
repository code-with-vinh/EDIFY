package com.edify.api.personalization.dto;

import java.time.Instant;
import java.util.List;

import com.edify.api.personalization.DailyTargetType;
import com.edify.api.personalization.LearnerLevel;
import com.edify.api.personalization.LearningGoal;

public record LearnerPreferenceResponse(
        Long id,
        LearnerLevel level,
        LearningGoal goal,
        List<LearningGoal> focusAreas,
        DailyTargetType dailyTargetType,
        int dailyTargetValue,
        String timezone,
        Instant updatedAt
) {
}
