package com.edify.api.personalization.dto;

import com.edify.api.common.AccessLabel;
import com.edify.api.personalization.PersonalizationContentType;

public record RecommendationItemResponse(
        PersonalizationContentType contentType,
        Long contentId,
        String title,
        String reason,
        int priority,
        AccessLabel accessLabel,
        boolean availableToLearner
) {
}
