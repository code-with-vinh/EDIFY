package com.edify.api.progress.dto;

import java.util.List;
import java.util.Map;

import com.edify.api.avatar.dto.AvatarEquipmentResponse;
import com.edify.api.common.ModuleType;
import com.edify.api.currency.dto.CurrencyWalletResponse;
import com.edify.api.personalization.dto.LearningActivityResponse;
import com.edify.api.personalization.dto.RecommendationResponse;
import com.edify.api.ranking.dto.RankingSummaryResponse;
import com.edify.api.placement.dto.PlacementSummaryResponse;

public record DashboardResponse(
        String welcomeMessage,
        String currentLevel,
        String learningGoal,
        Map<String, Object> todayTarget,
        List<ModuleType> modules,
        ProgressResponse progress,
        NextActivityResponse nextActivity,
        RecommendationResponse personalization,
        List<LearningActivityResponse> lastActivities,
        VocabularyProgressSummaryResponse vocabularyReview,
        RankingSummaryResponse ranking,
        CurrencyWalletResponse wallet,
        List<AvatarEquipmentResponse> avatarEquipment,
        PlacementSummaryResponse placement
) {
    public DashboardResponse(
            List<ModuleType> modules,
            ProgressResponse progress,
            NextActivityResponse nextActivity,
            RecommendationResponse personalization) {
        this(
                "Welcome back",
                null,
                null,
                Map.of(),
                modules,
                progress,
                nextActivity,
                personalization,
                List.of(),
                progress.vocabulary(),
                null,
                null,
                List.of(),
                null);
    }
}
