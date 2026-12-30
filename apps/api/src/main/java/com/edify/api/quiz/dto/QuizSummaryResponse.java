package com.edify.api.quiz.dto;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.Skill;

public record QuizSummaryResponse(
        Long id,
        String title,
        Skill skill,
        String topic,
        String level,
        AccessLabel accessLabel,
        PublishStatus publishStatus
) {
}
