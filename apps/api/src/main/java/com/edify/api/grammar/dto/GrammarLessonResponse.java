package com.edify.api.grammar.dto;

import java.util.List;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.question.dto.QuestionResponse;

public record GrammarLessonResponse(
        Long id,
        String title,
        String level,
        String topic,
        boolean completed,
        AccessLabel accessLabel,
        PublishStatus publishStatus,
        List<String> explanationBlocks,
        List<String> examples,
        List<QuestionResponse> questions
) {
}
