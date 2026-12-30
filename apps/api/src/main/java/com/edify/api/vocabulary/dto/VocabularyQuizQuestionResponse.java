package com.edify.api.vocabulary.dto;

import java.time.Instant;
import java.util.List;

import com.edify.api.vocabulary.VocabularyQuizQuestionType;

public record VocabularyQuizQuestionResponse(
        Long id,
        Long vocabularyId,
        VocabularyQuizQuestionType questionType,
        String questionText,
        List<VocabularyQuizAnswerOptionResponse> options,
        String selectedOptionId,
        Boolean isCorrect,
        String correctAnswer,
        Integer orderIndex,
        Instant answeredAt
) {
}
