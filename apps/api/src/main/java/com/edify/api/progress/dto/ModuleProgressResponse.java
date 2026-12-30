package com.edify.api.progress.dto;

import java.math.BigDecimal;

import com.edify.api.common.ModuleType;

public record ModuleProgressResponse(
        ModuleType module,
        int completedCount,
        long accessiblePublishedCount,
        BigDecimal completionPercentage
) {
}
