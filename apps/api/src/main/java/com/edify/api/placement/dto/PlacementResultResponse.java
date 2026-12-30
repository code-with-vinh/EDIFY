package com.edify.api.placement.dto;

import java.time.Instant;
import java.util.List;

import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.PlacementSkill;

public record PlacementResultResponse(
        LearnerLevel overallLevel,
        List<PlacementSkillResultResponse> skillLevels,
        double confidence,
        List<PlacementSkill> weakSkills,
        String recommendedPath,
        String nextGameArea,
        Instant completedAt,
        boolean retakeEligible,
        Instant nextRetakeAt,
        List<PlacementReviewItemResponse> reviewItems) {
}
