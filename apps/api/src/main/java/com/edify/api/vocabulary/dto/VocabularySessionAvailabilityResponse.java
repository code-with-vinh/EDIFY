package com.edify.api.vocabulary.dto;

public record VocabularySessionAvailabilityResponse(
        int requestedWordCount,
        int availableWordCount,
        boolean canStart
) {
}
