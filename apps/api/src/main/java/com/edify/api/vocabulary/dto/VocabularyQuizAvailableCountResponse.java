package com.edify.api.vocabulary.dto;

public record VocabularyQuizAvailableCountResponse(
        int requestedCount,
        int availableCount,
        boolean canStart,
        String message
) {
}
