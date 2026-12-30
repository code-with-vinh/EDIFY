package com.edify.api.placement.dto;

import java.time.Instant;
import java.util.Map;

import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.PlacementSkill;

public record PlacementSummaryResponse(
        LearnerLevel overallLevel,
        Map<PlacementSkill, LearnerLevel> skillLevels,
        double confidence,
        java.util.List<PlacementSkill> weakSkills,
        String recommendedPath,
        String nextGameArea,
        Instant completedAt,
        boolean retakeEligible,
        Instant nextRetakeAt) {
}
