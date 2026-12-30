package com.edify.api.personalization.dto;

import com.edify.api.personalization.PersonalizationContentType;

import jakarta.validation.constraints.NotNull;

public record BookmarkInput(
        @NotNull PersonalizationContentType contentType,
        @NotNull Long contentId
) {
}
