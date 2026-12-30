package com.edify.api.progress.dto;

import com.edify.api.common.ModuleType;

public record RecommendedNextActivityResponse(
        ModuleType moduleType,
        String title,
        String href,
        String reason
) {
}
