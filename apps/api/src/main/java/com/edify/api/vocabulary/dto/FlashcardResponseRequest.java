package com.edify.api.vocabulary.dto;

import com.edify.api.vocabulary.FlashcardResponse;

import jakarta.validation.constraints.NotNull;

public record FlashcardResponseRequest(
        @NotNull FlashcardResponse response
) {
}
