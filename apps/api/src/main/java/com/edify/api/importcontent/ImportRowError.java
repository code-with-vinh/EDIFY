package com.edify.api.importcontent;

import java.time.Instant;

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
import jakarta.persistence.Table;

@Entity
@Table(name = "import_row_errors")
public class ImportRowError {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "import_job_id", nullable = false)
    private ImportJob importJob;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "preview_row_id")
    private ImportPreviewRow previewRow;

    @Column(name = "row_number")
    private Integer rowNumber;

    @Column(name = "field_name", length = 120)
    private String fieldName;

    @Column(name = "error_code", nullable = false, length = 80)
    private String errorCode;

    @Column(nullable = false, columnDefinition = "text")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ImportErrorSeverity severity = ImportErrorSeverity.ERROR;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ImportRowError() {
    }

    public ImportRowError(ImportJob job, ImportPreviewRow row, String fieldName, String errorCode, String message, ImportErrorSeverity severity) {
        this.importJob = job;
        this.previewRow = row;
        this.rowNumber = row == null ? null : row.getRowNumber();
        this.fieldName = fieldName;
        this.errorCode = errorCode;
        this.message = message;
        this.severity = severity;
    }

    public ImportRowError(ImportJob job, Integer rowNumber, String fieldName, String errorCode, String message, ImportErrorSeverity severity) {
        this.importJob = job;
        this.rowNumber = rowNumber;
        this.fieldName = fieldName;
        this.errorCode = errorCode;
        this.message = message;
        this.severity = severity;
    }

    void attachRow(ImportPreviewRow row) {
        this.previewRow = row;
        this.rowNumber = row == null ? rowNumber : row.getRowNumber();
    }

    public String getFieldName() { return fieldName; }
    public String getErrorCode() { return errorCode; }
    public String getMessage() { return message; }
    public ImportErrorSeverity getSeverity() { return severity; }
}
