package com.edify.api.progress.dto;

import java.math.BigDecimal;

public record AttemptSummaryResponse(
        String attemptId,
        int totalQuestions,
        int correctAnswers,
        BigDecimal scorePercent
) {
}
