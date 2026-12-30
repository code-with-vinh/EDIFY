package com.edify.api.importcontent;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class ImportFileValidator {

    private static final Map<String, Set<String>> MIME_TYPES = Map.of(
            ".xlsx", Set.of("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream"),
            ".docx", Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/octet-stream"),
            ".txt", Set.of("text/plain", "application/octet-stream"));

    private final long maxFileSizeBytes;

    public ImportFileValidator(@Value("${app.import.max-file-size-mb:10}") long maxFileSizeMb) {
        this.maxFileSizeBytes = maxFileSizeMb * 1024 * 1024;
    }

    public ValidatedImportFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Import file must not be empty");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new IllegalArgumentException("Import file exceeds the configured size limit");
        }

        String originalFilename = file.getOriginalFilename() == null ? "import" : file.getOriginalFilename();
        String extension = extension(originalFilename);
        if (!MIME_TYPES.containsKey(extension)) {
            throw new IllegalArgumentException("Supported import file types are .xlsx, .docx, and .txt");
        }

        String contentType = file.getContentType() == null ? "" : file.getContentType();
        if (!contentType.isBlank() && !MIME_TYPES.get(extension).contains(contentType)) {
            throw new IllegalArgumentException("Import file MIME type does not match the selected extension");
        }

        return new ValidatedImportFile(originalFilename, extension, contentType.isBlank() ? "application/octet-stream" : contentType, file.getSize());
    }

    private String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        return filename.substring(dot).toLowerCase(Locale.ROOT);
    }

    public record ValidatedImportFile(
            String fileName,
            String extension,
            String mimeType,
            long sizeBytes
    ) {
    }
}
