package com.edify.api.vocabulary;

import java.util.List;
import java.util.Collection;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VocabularyProgressRepository extends JpaRepository<VocabularyProgress, Long> {

    boolean existsByUserIdAndVocabularyItem_Id(UUID userId, Long vocabularyItemId);

    List<VocabularyProgress> findByUserId(UUID userId);

    List<VocabularyProgress> findByUserIdAndVocabularyItem_IdIn(UUID userId, Collection<Long> vocabularyItemIds);

    long countByUserId(UUID userId);
}
