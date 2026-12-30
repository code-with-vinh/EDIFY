package com.edify.api.personalization.dto;

import java.time.Instant;

import com.edify.api.common.AccessLabel;
import com.edify.api.personalization.PersonalizationContentType;

public record BookmarkResponse(
        Long id,
        PersonalizationContentType contentType,
        Long contentId,
        String title,
        AccessLabel accessLabel,
        Instant createdAt
) {
}
