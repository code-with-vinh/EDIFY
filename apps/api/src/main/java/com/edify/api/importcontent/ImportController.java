package com.edify.api.importcontent;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.edify.api.importcontent.dto.ImportConfirmRequest;
import com.edify.api.importcontent.dto.ImportConfirmResponse;
import com.edify.api.importcontent.dto.ImportJobSummary;
import com.edify.api.importcontent.dto.ImportPreviewResponse;
import com.edify.api.security.CurrentUser;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/staff/import")
@Validated
public class ImportController {

    private final ImportPreviewService previewService;
    private final ImportConfirmService confirmService;
    private final ImportJobRepository importJobRepository;
    private final ImportMapper importMapper;

    public ImportController(
            ImportPreviewService previewService,
            ImportConfirmService confirmService,
            ImportJobRepository importJobRepository,
            ImportMapper importMapper) {
        this.previewService = previewService;
        this.confirmService = confirmService;
        this.importJobRepository = importJobRepository;
        this.importMapper = importMapper;
    }

    @PostMapping("/preview")
    @ResponseStatus(HttpStatus.CREATED)
    public ImportPreviewResponse preview(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam ImportContentType contentType,
            @RequestParam MultipartFile file) {
        return previewService.preview(contentType, file, currentUser.id());
    }

    @PostMapping("/confirm")
    public ImportConfirmResponse confirm(@Valid @RequestBody ImportConfirmRequest request) {
        return confirmService.confirm(request);
    }

    @GetMapping("/jobs")
    public List<ImportJobSummary> jobs(
            @RequestParam(required = false) ImportContentType contentType,
            @RequestParam(required = false) ImportJobStatus status) {
        return importJobRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(job -> contentType == null || job.getContentType() == contentType)
                .filter(job -> status == null || job.getStatus() == status)
                .map(importMapper::toSummary)
                .toList();
    }
}
