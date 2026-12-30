package com.edify.api.question.dto;

import java.math.BigDecimal;
import java.util.List;

public record AttemptResponse(
        String attemptId,
        int totalQuestions,
        int correctAnswers,
        BigDecimal scorePercent,
        List<AttemptFeedbackResponse> feedback,
        Integer xpEarned,
        Integer nonLaEarned
) {
    public AttemptResponse(
            String attemptId,
            int totalQuestions,
            int correctAnswers,
            BigDecimal scorePercent,
            List<AttemptFeedbackResponse> feedback) {
        this(attemptId, totalQuestions, correctAnswers, scorePercent, feedback, null, null);
    }
}
