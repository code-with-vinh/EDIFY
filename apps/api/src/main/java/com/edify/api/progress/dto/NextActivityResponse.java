package com.edify.api.progress.dto;

import com.edify.api.common.ModuleType;

public record NextActivityResponse(
        ModuleType moduleType,
        String title,
        String href
) {
}
