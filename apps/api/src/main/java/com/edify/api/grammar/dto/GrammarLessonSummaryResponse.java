package com.edify.api.grammar.dto;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;

public record GrammarLessonSummaryResponse(
        Long id,
        String title,
        String level,
        String topic,
        boolean completed,
        AccessLabel accessLabel,
        PublishStatus publishStatus
) {
}
