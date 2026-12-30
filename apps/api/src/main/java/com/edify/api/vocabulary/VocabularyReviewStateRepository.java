package com.edify.api.vocabulary;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VocabularyReviewStateRepository extends JpaRepository<VocabularyReviewState, Long> {

    Optional<VocabularyReviewState> findByUserIdAndVocabularyItem_Id(UUID userId, Long vocabularyItemId);

    List<VocabularyReviewState> findByUserId(UUID userId);

    long countByUserId(UUID userId);

    long countByUserIdAndStatus(UUID userId, VocabularyReviewStatus status);

    long countByUserIdAndNextReviewAtLessThanEqual(UUID userId, Instant nextReviewAt);
}
