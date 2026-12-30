package com.edify.api.vocabulary;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VocabularyQuizQuestionRepository extends JpaRepository<VocabularyQuizQuestion, Long> {

    Optional<VocabularyQuizQuestion> findByIdAndSessionId(Long id, Long sessionId);
}
