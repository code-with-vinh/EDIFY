package com.edify.api.personalization.dto;

import com.edify.api.personalization.PersonalizationContentType;

public record BookmarkToggleResponse(
        PersonalizationContentType contentType,
        Long contentId,
        boolean bookmarked
) {
}
