package com.edify.api.importcontent;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "import_preview_rows")
public class ImportPreviewRow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "import_job_id", nullable = false)
    private ImportJob importJob;

    @Column(name = "row_number", nullable = false)
    private int rowNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 30)
    private ImportContentType contentType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "normalized_payload", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> normalizedPayload;

    @Enumerated(EnumType.STRING)
    @Column(name = "validation_status", nullable = false, length = 20)
    private ImportRowStatus validationStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "duplicate_status", nullable = false, length = 50)
    private DuplicateStatus duplicateStatus = DuplicateStatus.NONE;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "warning_messages", nullable = false, columnDefinition = "jsonb")
    private List<String> warningMessages = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "corrected_payload", columnDefinition = "jsonb")
    private Map<String, Object> correctedPayload;

    @Column(name = "created_content_type", length = 30)
    private String createdContentType;

    @Column(name = "created_content_id")
    private Long createdContentId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "previewRow", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ImportRowError> errors = new ArrayList<>();

    protected ImportPreviewRow() {
    }

    public ImportPreviewRow(ImportJob job, int rowNumber, ImportContentType contentType, Map<String, Object> payload) {
        this.importJob = job;
        this.rowNumber = rowNumber;
        this.contentType = contentType;
        this.normalizedPayload = payload;
    }

    public void mark(ImportRowStatus status, DuplicateStatus duplicateStatus, List<String> warnings) {
        this.validationStatus = status;
        this.duplicateStatus = duplicateStatus;
        this.warningMessages = warnings == null ? List.of() : warnings;
        this.updatedAt = Instant.now();
    }

    public void addError(ImportRowError error) {
        error.attachRow(this);
        errors.add(error);
    }

    public void replaceValidation(
            ImportRowStatus status,
            DuplicateStatus duplicateStatus,
            List<String> warnings,
            List<ImportRowError> validationErrors) {
        this.validationStatus = status;
        this.duplicateStatus = duplicateStatus;
        this.warningMessages = warnings == null ? List.of() : warnings;
        this.errors.clear();
        (validationErrors == null ? List.<ImportRowError>of() : validationErrors).forEach(this::addError);
        this.updatedAt = Instant.now();
    }

    public void applyCorrection(Map<String, Object> correctedPayload) {
        this.correctedPayload = correctedPayload;
        this.normalizedPayload = correctedPayload;
        this.updatedAt = Instant.now();
    }

    public void markCreated(String createdContentType, Long createdContentId) {
        this.createdContentType = createdContentType;
        this.createdContentId = createdContentId;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public ImportJob getImportJob() { return importJob; }
    public int getRowNumber() { return rowNumber; }
    public ImportContentType getContentType() { return contentType; }
    public Map<String, Object> getNormalizedPayload() { return normalizedPayload; }
    public ImportRowStatus getValidationStatus() { return validationStatus; }
    public DuplicateStatus getDuplicateStatus() { return duplicateStatus; }
    public List<String> getWarningMessages() { return warningMessages; }
    public List<ImportRowError> getErrors() { return errors; }
    public Long getCreatedContentId() { return createdContentId; }
    public String getCreatedContentType() { return createdContentType; }
}
