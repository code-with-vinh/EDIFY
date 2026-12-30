package com.edify.api.question.dto;

import jakarta.validation.constraints.NotNull;

public record AttemptAnswerRequest(
        @NotNull Long questionId,
        @NotNull Long answerOptionId
) {
}
