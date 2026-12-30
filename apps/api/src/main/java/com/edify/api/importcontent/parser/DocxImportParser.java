package com.edify.api.importcontent.parser;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import com.edify.api.importcontent.ImportContentType;
import com.edify.api.importcontent.ImportPayloads;

@Component
public class DocxImportParser implements ImportParser {

    @Override
    public boolean supports(String extension) {
        return ".docx".equalsIgnoreCase(extension);
    }

    @Override
    public List<ParsedImportRow> parse(InputStream inputStream, ImportContentType contentType) throws IOException {
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            List<ParsedImportRow> rows = new ArrayList<>();
            document.getTables().forEach(table -> {
                if (table.getRows().size() < 2) {
                    return;
                }
                List<String> headers = table.getRow(0).getTableCells().stream()
                        .map(cell -> ImportPayloads.canonicalKey(cell.getText()))
                        .toList();
                for (int index = 1; index < table.getRows().size(); index++) {
                    Map<String, Object> payload = new LinkedHashMap<>();
                    var cells = table.getRow(index).getTableCells();
                    for (int cellIndex = 0; cellIndex < Math.min(headers.size(), cells.size()); cellIndex++) {
                        String header = headers.get(cellIndex);
                        String value = cells.get(cellIndex).getText();
                        if (header != null && value != null && !value.isBlank()) {
                            payload.put(header, value.trim());
                        }
                    }
                    if (!payload.isEmpty()) {
                        rows.add(new ParsedImportRow(index + 1, payload));
                    }
                }
            });

            if (!rows.isEmpty()) {
                return rows;
            }

            List<String> lines = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText() == null ? "" : paragraph.getText().trim())
                    .filter(text -> !text.isBlank())
                    .toList();
            return DelimitedImportLineParser.parseLines(lines, 1);
        }
    }
}
