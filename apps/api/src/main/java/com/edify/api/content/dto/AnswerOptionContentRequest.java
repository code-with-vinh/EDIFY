package com.edify.api.content.dto;

import jakarta.validation.constraints.NotBlank;

public record AnswerOptionContentRequest(
        @NotBlank String label,
        @NotBlank String text,
        boolean correct
) {
}
