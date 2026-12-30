package com.edify.api.personalization.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.edify.api.personalization.LearningActivityType;
import com.edify.api.personalization.LearningModule;

public record LearningActivityResponse(
        Long id,
        LearningActivityType activityType,
        LearningModule module,
        Long targetId,
        String targetTitle,
        String summary,
        BigDecimal score,
        String metadataJson,
        Instant createdAt
) {
}
