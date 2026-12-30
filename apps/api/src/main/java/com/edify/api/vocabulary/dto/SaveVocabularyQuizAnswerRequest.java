package com.edify.api.vocabulary.dto;

import jakarta.validation.constraints.NotBlank;

public record SaveVocabularyQuizAnswerRequest(
        @NotBlank String selectedOptionId
) {
}
