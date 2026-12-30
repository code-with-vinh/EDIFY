package com.edify.api.vocabulary.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import com.edify.api.vocabulary.VocabularyFlashcardSource;

public record CreateVocabularySessionRequest(
        String topic,
        String level,
        @NotNull @Min(1) Integer wordCount,
        Boolean reviewMode,
        VocabularyFlashcardSource wordSource
) {
    public boolean reviewModeValue() {
        return Boolean.TRUE.equals(reviewMode);
    }

    public VocabularyFlashcardSource wordSourceOrDefault() {
        if (wordSource != null) {
            return wordSource;
        }
        return reviewModeValue() ? VocabularyFlashcardSource.LEARNED_WORDS : VocabularyFlashcardSource.NEW_WORDS;
    }
}
