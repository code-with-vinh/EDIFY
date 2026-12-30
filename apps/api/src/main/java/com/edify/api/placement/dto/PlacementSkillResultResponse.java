package com.edify.api.placement.dto;

import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.PlacementSkill;

public record PlacementSkillResultResponse(
        PlacementSkill skill,
        LearnerLevel level,
        double confidence,
        int questionCount) {
}
