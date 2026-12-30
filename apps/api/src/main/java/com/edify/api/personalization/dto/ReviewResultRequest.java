package com.edify.api.personalization.dto;

import com.edify.api.personalization.ReviewResult;

import jakarta.validation.constraints.NotNull;

public record ReviewResultRequest(
        @NotNull ReviewResult result
) {
}
