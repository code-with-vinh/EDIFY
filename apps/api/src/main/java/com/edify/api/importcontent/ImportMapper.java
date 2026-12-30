package com.edify.api.importcontent;

import org.springframework.stereotype.Component;

import com.edify.api.importcontent.dto.ImportJobSummary;
import com.edify.api.importcontent.dto.ImportPreviewRowResponse;
import com.edify.api.importcontent.dto.ImportRowErrorResponse;

@Component
public class ImportMapper {

    public ImportJobSummary toSummary(ImportJob job) {
        return new ImportJobSummary(
                job.getId(),
                job.getContentType(),
                job.getFileName(),
                job.getStatus(),
                job.getTotalRows(),
                job.getValidRows(),
                job.getInvalidRows(),
                job.getDuplicateRows(),
                job.getSuccessCount(),
                job.getFailedCount(),
                job.getCreatedAt());
    }

    public ImportPreviewRowResponse toRowResponse(ImportPreviewRow row) {
        return new ImportPreviewRowResponse(
                row.getId(),
                row.getRowNumber(),
                row.getValidationStatus(),
                row.getDuplicateStatus(),
                row.getNormalizedPayload(),
                row.getErrors().stream().map(this::toErrorResponse).toList(),
                row.getWarningMessages());
    }

    private ImportRowErrorResponse toErrorResponse(ImportRowError error) {
        return new ImportRowErrorResponse(
                error.getFieldName(),
                error.getErrorCode(),
                error.getMessage(),
                error.getSeverity());
    }
}
