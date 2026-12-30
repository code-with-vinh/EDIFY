package com.edify.api.placement.dto;

import java.util.List;

import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.PlacementSkill;

public record PlacementProgressResponse(
        PlacementSkill currentSkill,
        List<PlacementSkill> completedSkills,
        int answeredQuestions,
        int maximumQuestions,
        LearnerLevel estimatedLevelSoFar) {
}
