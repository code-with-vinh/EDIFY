package com.edify.api.vocabulary.dto;

public record VocabularyQuizWrongWordResponse(
        Long vocabularyId,
        String word,
        String meaning,
        Integer masteryScore,
        String status
) {
}
