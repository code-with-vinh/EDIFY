package com.edify.api.importcontent.dto;

import java.util.List;

public record ImportPreviewResponse(
        ImportJobSummary job,
        List<ImportPreviewRowResponse> rows
) {
}
