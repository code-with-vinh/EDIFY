package com.edify.api.importcontent.dto;

import java.time.Instant;

import com.edify.api.importcontent.ImportContentType;
import com.edify.api.importcontent.ImportJobStatus;

public record ImportJobSummary(
        Long id,
        ImportContentType contentType,
        String fileName,
        ImportJobStatus status,
        int totalRows,
        int validRows,
        int invalidRows,
        int duplicateRows,
        int successCount,
        int failedCount,
        Instant createdAt
) {
}
