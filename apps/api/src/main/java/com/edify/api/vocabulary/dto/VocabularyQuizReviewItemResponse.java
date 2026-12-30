package com.edify.api.vocabulary.dto;

public record VocabularyQuizReviewItemResponse(
        Long questionId,
        Long vocabularyId,
        String questionText,
        String selectedAnswer,
        String correctAnswer,
        boolean isCorrect,
        String exampleSentence,
        String explanation
) {
}
