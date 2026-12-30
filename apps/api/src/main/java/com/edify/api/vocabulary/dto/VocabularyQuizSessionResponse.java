package com.edify.api.vocabulary.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.edify.api.vocabulary.VocabularyQuizDirection;
import com.edify.api.vocabulary.VocabularyQuizSessionStatus;
import com.edify.api.vocabulary.VocabularyQuizWordSource;

public record VocabularyQuizSessionResponse(
        Long id,
        VocabularyQuizDirection direction,
        String wordType,
        String level,
        String topic,
        VocabularyQuizWordSource wordSource,
        int requestedCount,
        int actualCount,
        VocabularyQuizSessionStatus status,
        BigDecimal scorePercent,
        int correctCount,
        int wrongCount,
        Long originalSessionId,
        Instant startedAt,
        Instant completedAt,
        List<VocabularyQuizQuestionResponse> questions
) {
}
