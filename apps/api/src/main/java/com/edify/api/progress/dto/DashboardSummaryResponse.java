package com.edify.api.progress.dto;

import java.util.List;
import java.util.Map;

import com.edify.api.common.ModuleType;
import com.edify.api.personalization.dto.LearningActivityResponse;
import com.edify.api.personalization.dto.RecommendationResponse;

public record DashboardSummaryResponse(
        String welcomeMessage,
        String currentLevel,
        String learningGoal,
        Map<String, Object> todayTarget,
        List<ModuleType> modules,
        ProgressResponse progress,
        RecommendedNextActivityResponse recommendedNextActivity,
        RecommendationResponse personalization,
        List<LearningActivityResponse> lastActivities,
        VocabularyProgressSummaryResponse vocabularyReview
) {
}
