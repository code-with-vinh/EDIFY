package com.edify.api.personalization;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VocabularyReviewItemRepository extends JpaRepository<VocabularyReviewItem, Long> {

    List<VocabularyReviewItem> findByUserIdAndDueDateLessThanEqualOrderByDueDateAsc(UUID userId, LocalDate dueDate);

    Optional<VocabularyReviewItem> findByIdAndUserId(Long id, UUID userId);

    boolean existsByUserIdAndVocabularyItem_Id(UUID userId, Long vocabularyItemId);
}
