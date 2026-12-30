package com.edify.api.personalization.dto;

import java.util.List;
import java.util.Map;

public record RecommendationResponse(
        boolean premiumActive,
        Map<String, Object> basicPlan,
        Map<String, Object> targetProgress,
        int studyStreak,
        String weakestSkill,
        List<RecommendationItemResponse> items
) {
}
