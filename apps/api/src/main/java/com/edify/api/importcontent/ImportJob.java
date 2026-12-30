package com.edify.api.importcontent;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.edify.api.user.User;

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
@Table(name = "import_jobs")
public class ImportJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 30)
    private ImportContentType contentType;

    @Column(name = "file_name", nullable = false, columnDefinition = "text")
    private String fileName;

    @Column(name = "file_extension", nullable = false, length = 20)
    private String fileExtension;

    @Column(name = "mime_type", nullable = false, length = 120)
    private String mimeType;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(name = "import_mode", nullable = false, length = 20)
    private ImportMode importMode = ImportMode.PARTIAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ImportJobStatus status = ImportJobStatus.PREVIEWED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "importer_user_id", nullable = false)
    private User importer;

    @Column(name = "total_rows", nullable = false)
    private int totalRows;

    @Column(name = "valid_rows", nullable = false)
    private int validRows;

    @Column(name = "invalid_rows", nullable = false)
    private int invalidRows;

    @Column(name = "duplicate_rows", nullable = false)
    private int duplicateRows;

    @Column(name = "warning_rows", nullable = false)
    private int warningRows;

    @Column(name = "success_count", nullable = false)
    private int successCount;

    @Column(name = "failed_count", nullable = false)
    private int failedCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @OneToMany(mappedBy = "importJob", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ImportPreviewRow> rows = new ArrayList<>();

    protected ImportJob() {
    }

    public ImportJob(ImportContentType contentType, String fileName, String fileExtension, String mimeType, long fileSizeBytes, User importer) {
        this.contentType = contentType;
        this.fileName = fileName;
        this.fileExtension = fileExtension;
        this.mimeType = mimeType;
        this.fileSizeBytes = fileSizeBytes;
        this.importer = importer;
    }

    public void addRow(ImportPreviewRow row) {
        rows.add(row);
    }

    public void updatePreviewCounts() {
        this.totalRows = rows.size();
        this.validRows = (int) rows.stream().filter(row -> row.getValidationStatus() == ImportRowStatus.VALID).count();
        this.invalidRows = totalRows - validRows;
        this.duplicateRows = (int) rows.stream().filter(row -> row.getDuplicateStatus() != DuplicateStatus.NONE).count();
        this.warningRows = (int) rows.stream().filter(row -> !row.getWarningMessages().isEmpty()).count();
    }

    public void complete(ImportMode mode, int successCount, int failedCount) {
        this.importMode = mode;
        this.successCount = successCount;
        this.failedCount = failedCount;
        this.confirmedAt = Instant.now();
        this.completedAt = this.confirmedAt;
        this.status = failedCount > 0 && successCount > 0 ? ImportJobStatus.PARTIALLY_IMPORTED : ImportJobStatus.CONFIRMED;
        if (successCount == 0 && failedCount > 0) {
            this.status = ImportJobStatus.FAILED;
        }
    }

    public Long getId() { return id; }
    public ImportContentType getContentType() { return contentType; }
    public String getFileName() { return fileName; }
    public ImportJobStatus getStatus() { return status; }
    public int getTotalRows() { return totalRows; }
    public int getValidRows() { return validRows; }
    public int getInvalidRows() { return invalidRows; }
    public int getDuplicateRows() { return duplicateRows; }
    public int getSuccessCount() { return successCount; }
    public int getFailedCount() { return failedCount; }
    public Instant getCreatedAt() { return createdAt; }
    public List<ImportPreviewRow> getRows() { return rows; }
}
