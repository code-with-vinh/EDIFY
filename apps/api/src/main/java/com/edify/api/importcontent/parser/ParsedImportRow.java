package com.edify.api.importcontent.parser;

import java.util.Map;

public record ParsedImportRow(
        int rowNumber,
        Map<String, Object> payload
) {
}
