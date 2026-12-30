package com.edify.api.vocabulary;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VocabularyLearningSessionItemRepository extends JpaRepository<VocabularyLearningSessionItem, Long> {

    Optional<VocabularyLearningSessionItem> findByIdAndSessionUserId(Long id, UUID userId);
}
