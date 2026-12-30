package com.edify.api.importcontent.dto;

import java.util.List;
import java.util.Map;

import com.edify.api.importcontent.DuplicateStatus;
import com.edify.api.importcontent.ImportRowStatus;

public record ImportPreviewRowResponse(
        Long id,
        int rowNumber,
        ImportRowStatus status,
        DuplicateStatus duplicateStatus,
        Map<String, Object> payload,
        List<ImportRowErrorResponse> errors,
        List<String> warnings
) {
}
