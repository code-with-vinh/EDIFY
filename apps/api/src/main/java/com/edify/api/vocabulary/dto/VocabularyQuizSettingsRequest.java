package com.edify.api.vocabulary.dto;

import com.edify.api.vocabulary.VocabularyQuizDirection;
import com.edify.api.vocabulary.VocabularyQuizWordSource;

import jakarta.validation.constraints.NotNull;

public record VocabularyQuizSettingsRequest(
        @NotNull VocabularyQuizDirection direction,
        String wordType,
        String level,
        String topic,
        @NotNull VocabularyQuizWordSource wordSource,
        @NotNull Integer requestedCount
) {
}
