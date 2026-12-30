package com.edify.api.importcontent.parser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.stereotype.Component;

import com.edify.api.importcontent.ImportContentType;

@Component
public class TxtImportParser implements ImportParser {

    @Override
    public boolean supports(String extension) {
        return ".txt".equalsIgnoreCase(extension);
    }

    @Override
    public List<ParsedImportRow> parse(InputStream inputStream, ImportContentType contentType) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            return DelimitedImportLineParser.parseLines(reader.lines().toList(), 1);
        }
    }
}
