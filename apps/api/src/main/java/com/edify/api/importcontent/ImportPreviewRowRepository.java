package com.edify.api.importcontent;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportPreviewRowRepository extends JpaRepository<ImportPreviewRow, Long> {

    List<ImportPreviewRow> findByImportJobIdOrderByRowNumberAsc(Long importJobId);
}
