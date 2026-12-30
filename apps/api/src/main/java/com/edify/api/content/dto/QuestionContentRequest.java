package com.edify.api.content.dto;

import java.util.List;

import com.edify.api.common.Skill;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public record QuestionContentRequest(
        @NotBlank String prompt,
        Skill skill,
        String topic,
        String explanation,
        @NotEmpty List<@Valid AnswerOptionContentRequest> options
) {
}
