package com.edify.api.importcontent;

import java.util.List;
import java.util.Map;

public record ImportValidationResult(
        Map<String, Object> payload,
        ImportRowStatus status,
        DuplicateStatus duplicateStatus,
        List<String> warnings,
        List<ImportRowError> errors
) {
    public boolean valid() {
        return status == ImportRowStatus.VALID && duplicateStatus == DuplicateStatus.NONE;
    }
}
