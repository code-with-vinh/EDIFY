package com.edify.api.importcontent;

import java.io.IOException;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.edify.api.importcontent.dto.ImportPreviewResponse;
import com.edify.api.importcontent.parser.ImportParser;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class ImportPreviewService {

    private final ImportFileValidator fileValidator;
    private final List<ImportParser> parsers;
    private final ImportValidationService validationService;
    private final ImportJobRepository importJobRepository;
    private final UserRepository userRepository;
    private final ImportMapper importMapper;

    public ImportPreviewService(
            ImportFileValidator fileValidator,
            List<ImportParser> parsers,
            ImportValidationService validationService,
            ImportJobRepository importJobRepository,
            UserRepository userRepository,
            ImportMapper importMapper) {
        this.fileValidator = fileValidator;
        this.parsers = parsers;
        this.validationService = validationService;
        this.importJobRepository = importJobRepository;
        this.userRepository = userRepository;
        this.importMapper = importMapper;
    }

    @Transactional
    public ImportPreviewResponse preview(ImportContentType contentType, MultipartFile file, java.util.UUID importerUserId) {
        var validatedFile = fileValidator.validate(file);
        ImportParser parser = parsers.stream()
                .filter(candidate -> candidate.supports(validatedFile.extension()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No parser is configured for this import file"));
        User importer = userRepository.findById(importerUserId).orElseThrow();

        ImportJob job = new ImportJob(
                contentType,
                validatedFile.fileName(),
                validatedFile.extension(),
                validatedFile.mimeType(),
                validatedFile.sizeBytes(),
                importer);

        try {
            var uploadKeys = validationServiceDuplicateKeys();
            var parsedRows = parser.parse(file.getInputStream(), contentType);
            for (var parsedRow : parsedRows) {
                ImportValidationResult result = validationService.validate(job, parsedRow.rowNumber(), contentType, parsedRow.payload(), uploadKeys);
                ImportPreviewRow row = new ImportPreviewRow(job, parsedRow.rowNumber(), contentType, result.payload());
                row.mark(result.status(), result.duplicateStatus(), result.warnings());
                result.errors().forEach(row::addError);
                job.addRow(row);
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("Could not parse import file");
        }

        if (job.getRows().isEmpty()) {
            throw new IllegalArgumentException("Import file did not contain any usable rows");
        }
        job.updatePreviewCounts();
        ImportJob saved = importJobRepository.save(job);
        return new ImportPreviewResponse(
                importMapper.toSummary(saved),
                saved.getRows().stream().map(importMapper::toRowResponse).toList());
    }

    private java.util.Set<String> validationServiceDuplicateKeys() {
        return new java.util.HashSet<>();
    }
}
