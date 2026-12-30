package com.edify.api.importcontent.parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.edify.api.importcontent.ImportPayloads;

final class DelimitedImportLineParser {

    private DelimitedImportLineParser() {
    }

    static List<ParsedImportRow> parseLines(List<String> lines, int startRowNumber) {
        List<ParsedImportRow> rows = new ArrayList<>();
        int rowNumber = startRowNumber;
        for (String line : lines) {
            if (line == null || line.isBlank()) {
                rowNumber++;
                continue;
            }
            Map<String, Object> payload = parseLine(line);
            if (!payload.isEmpty()) {
                rows.add(new ParsedImportRow(rowNumber, payload));
            }
            rowNumber++;
        }
        return rows;
    }

    private static Map<String, Object> parseLine(String line) {
        Map<String, Object> payload = new LinkedHashMap<>();
        String[] segments = line.split(";");
        for (String segment : segments) {
            String[] pair = segment.split("[:=]", 2);
            if (pair.length == 2) {
                String key = ImportPayloads.canonicalKey(pair[0]);
                if (key != null && !pair[1].isBlank()) {
                    payload.put(key, pair[1].trim());
                }
            }
        }
        return payload;
    }
}
