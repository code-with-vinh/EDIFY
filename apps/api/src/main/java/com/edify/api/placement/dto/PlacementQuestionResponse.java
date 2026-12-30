package com.edify.api.placement.dto;

import java.util.List;

import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.PlacementQuestionType;
import com.edify.api.placement.PlacementSkill;

public record PlacementQuestionResponse(
        String id,
        PlacementSkill skill,
        LearnerLevel level,
        PlacementQuestionType type,
        String question,
        String passage,
        String audioUrl,
        Integer audioDurationSec,
        List<String> options,
        int estimatedTimeSec) {
}
