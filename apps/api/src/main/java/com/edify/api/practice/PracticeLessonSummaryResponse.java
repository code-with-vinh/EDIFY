package com.edify.api.practice;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;

public record PracticeLessonSummaryResponse(
        Long id,
        String title,
        String level,
        String topic,
        boolean completed,
        AccessLabel accessLabel,
        PublishStatus publishStatus
) {
}
