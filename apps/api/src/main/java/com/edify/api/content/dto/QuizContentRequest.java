package com.edify.api.content.dto;

import java.util.List;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.Skill;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record QuizContentRequest(
        @NotBlank String title,
        @NotNull Skill skill,
        String topic,
        String level,
        String description,
        @NotEmpty List<@Valid QuestionContentRequest> questions,
        AccessLabel accessLabel
) {
}
