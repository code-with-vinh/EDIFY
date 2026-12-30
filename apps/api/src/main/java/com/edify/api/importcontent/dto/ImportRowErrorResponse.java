package com.edify.api.importcontent.dto;

import com.edify.api.importcontent.ImportErrorSeverity;

public record ImportRowErrorResponse(
        String fieldName,
        String errorCode,
        String message,
        ImportErrorSeverity severity
) {
}
