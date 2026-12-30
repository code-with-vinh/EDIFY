package com.edify.api.question.dto;

import java.util.List;

public record QuestionResponse(
        Long id,
        String prompt,
        String explanation,
        List<AnswerOptionResponse> options
) {
}
