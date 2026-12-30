package com.edify.api.question.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record AttemptRequest(
        @NotEmpty List<@Valid AttemptAnswerRequest> answers
) {
}
