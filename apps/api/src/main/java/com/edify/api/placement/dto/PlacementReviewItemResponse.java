package com.edify.api.placement.dto;

import java.util.List;

import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.PlacementQuestionType;
import com.edify.api.placement.PlacementSkill;

public record PlacementReviewItemResponse(
        String questionId,
        PlacementSkill skill,
        LearnerLevel level,
        PlacementQuestionType type,
        String question,
        String passage,
        String audioUrl,
        Integer audioDurationSec,
        String transcript,
        List<String> options,
        String selectedAnswer,
        String correctAnswer,
        boolean correct,
        String explanation,
        int timeSpentMs) {
}
