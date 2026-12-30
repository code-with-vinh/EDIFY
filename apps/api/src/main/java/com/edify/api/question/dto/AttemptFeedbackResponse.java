package com.edify.api.question.dto;

public record AttemptFeedbackResponse(
        Long questionId,
        Long selectedOptionId,
        Long correctOptionId,
        boolean correct
) {
}
