package com.edify.api.placement.dto;

import java.util.List;

import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.PlacementContentStatus;
import com.edify.api.placement.PlacementQuestionType;
import com.edify.api.placement.PlacementSkill;

public record PlacementQuestionAdminResponse(
        String id,
        PlacementSkill skill,
        LearnerLevel level,
        PlacementQuestionType type,
        String passageId,
        String audioId,
        String question,
        List<String> options,
        String answer,
        String explanation,
        int difficulty,
        List<String> tags,
        int estimatedTimeSec,
        PlacementContentStatus status) {
}
