package com.edify.api.importcontent.parser;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import com.edify.api.importcontent.ImportContentType;

public interface ImportParser {

    boolean supports(String extension);

    List<ParsedImportRow> parse(InputStream inputStream, ImportContentType contentType) throws IOException;
}
