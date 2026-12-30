package com.edify.api.content.dto;

import com.edify.api.common.AccessLabel;

import jakarta.validation.constraints.NotBlank;

public record VocabularyContentRequest(
        @NotBlank String lessonTitle,
        @NotBlank String word,
        @NotBlank String meaning,
        String pronunciationText,
        String exampleSentence,
        String exampleSentenceMeaning,
        @NotBlank String level,
        @NotBlank String topic,
        AccessLabel accessLabel
) {
}
