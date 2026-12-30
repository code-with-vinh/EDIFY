package com.edify.api.content.dto;

import java.util.List;

import com.edify.api.common.AccessLabel;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public record ListeningContentRequest(
        @NotBlank String title,
        @NotBlank String level,
        @NotBlank String topic,
        @NotBlank String audioUrl,
        @NotBlank String transcript,
        @NotEmpty List<@Valid QuestionContentRequest> questions,
        AccessLabel accessLabel
) {
}
