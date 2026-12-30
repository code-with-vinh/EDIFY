package com.edify.api.importcontent.dto;

import java.util.List;
import java.util.Map;

import com.edify.api.common.AccessLabel;
import com.edify.api.importcontent.ImportMode;

import jakarta.validation.constraints.NotNull;

public record ImportConfirmRequest(
        @NotNull Long importJobId,
        @NotNull ImportMode importMode,
        @NotNull
        AccessLabel accessLabel,
        List<RowCorrection> rowCorrections
) {
    public record RowCorrection(
            @NotNull Long rowId,
            @NotNull Map<String, Object> correctedPayload
    ) {
    }
}
