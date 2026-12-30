package com.edify.api.importcontent;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportJobRepository extends JpaRepository<ImportJob, Long> {

    List<ImportJob> findAllByOrderByCreatedAtDesc();
}
