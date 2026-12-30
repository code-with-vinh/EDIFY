package com.edify.api.importcontent.parser;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

import com.edify.api.importcontent.ImportContentType;
import com.edify.api.importcontent.ImportPayloads;

@Component
public class XlsxImportParser implements ImportParser {

    @Override
    public boolean supports(String extension) {
        return ".xlsx".equalsIgnoreCase(extension);
    }

    @Override
    public List<ParsedImportRow> parse(InputStream inputStream, ImportContentType contentType) throws IOException {
        try (var workbook = WorkbookFactory.create(inputStream)) {
            if (workbook.getNumberOfSheets() == 0) {
                return List.of();
            }
            var sheet = workbook.getSheetAt(0);
            var headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) {
                return List.of();
            }

            DataFormatter formatter = new DataFormatter();
            List<String> headers = new ArrayList<>();
            for (int cellIndex = 0; cellIndex < headerRow.getLastCellNum(); cellIndex++) {
                headers.add(ImportPayloads.canonicalKey(formatter.formatCellValue(headerRow.getCell(cellIndex))));
            }

            List<ParsedImportRow> rows = new ArrayList<>();
            for (int rowIndex = sheet.getFirstRowNum() + 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                var row = sheet.getRow(rowIndex);
                if (row == null) {
                    continue;
                }
                Map<String, Object> payload = new LinkedHashMap<>();
                for (int cellIndex = 0; cellIndex < headers.size(); cellIndex++) {
                    String header = headers.get(cellIndex);
                    String value = formatter.formatCellValue(row.getCell(cellIndex));
                    if (header != null && value != null && !value.isBlank()) {
                        payload.put(header, value.trim());
                    }
                }
                if (!payload.isEmpty()) {
                    rows.add(new ParsedImportRow(rowIndex + 1, payload));
                }
            }
            return rows;
        } catch (RuntimeException exception) {
            throw new IOException("Could not parse XLSX import file", exception);
        }
    }
}
