package com.edify.api.progress.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.edify.api.common.ModuleType;

public record RecentScoreResponse(
        String attemptId,
        ModuleType module,
        Long targetId,
        String targetTitle,
        int totalQuestions,
        int correctAnswers,
        BigDecimal scorePercent,
        Instant occurredAt
) {
}
