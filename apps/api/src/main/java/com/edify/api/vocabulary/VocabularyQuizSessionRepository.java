package com.edify.api.vocabulary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VocabularyQuizSessionRepository extends JpaRepository<VocabularyQuizSession, Long> {

    Optional<VocabularyQuizSession> findByIdAndUserId(Long id, UUID userId);

    long countByUserIdAndStatus(UUID userId, VocabularyQuizSessionStatus status);

    List<VocabularyQuizSession> findTop5ByUserIdAndStatusOrderByCompletedAtDesc(UUID userId, VocabularyQuizSessionStatus status);
}
