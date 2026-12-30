package com.edify.api.vocabulary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VocabularyLearningSessionRepository extends JpaRepository<VocabularyLearningSession, Long> {

    Optional<VocabularyLearningSession> findByIdAndUserId(Long id, UUID userId);

    List<VocabularyLearningSession> findTop5ByUserIdAndStatusOrderByStartedAtDesc(UUID userId, VocabularyLearningSessionStatus status);
}
