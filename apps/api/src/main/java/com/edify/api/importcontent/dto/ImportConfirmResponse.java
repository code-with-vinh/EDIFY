package com.edify.api.importcontent.dto;

import java.util.List;

import com.edify.api.common.AccessLabel;

public record ImportConfirmResponse(
        ImportJobSummary job,
        List<CreatedDraft> createdDrafts,
        List<ImportPreviewRowResponse> failedRows
) {
    public record CreatedDraft(
            String contentType,
            Long contentId,
            AccessLabel accessLabel
    ) {
    }
}
