package com.edify.api.practice;

import java.util.List;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.question.dto.QuestionResponse;

public record ListeningLessonResponse(
        Long id,
        String title,
        String level,
        String topic,
        boolean completed,
        AccessLabel accessLabel,
        PublishStatus publishStatus,
        String audioUrl,
        String transcript,
        List<QuestionResponse> questions
) {
}
