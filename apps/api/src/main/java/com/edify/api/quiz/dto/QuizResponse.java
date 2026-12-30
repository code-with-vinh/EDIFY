package com.edify.api.quiz.dto;

import java.util.List;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.Skill;
import com.edify.api.question.dto.QuestionResponse;

public record QuizResponse(
        Long id,
        String title,
        Skill skill,
        String topic,
        String level,
        String description,
        AccessLabel accessLabel,
        PublishStatus publishStatus,
        List<QuestionResponse> questions
) {
}
