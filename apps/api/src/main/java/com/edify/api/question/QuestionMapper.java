package com.edify.api.question;

import org.springframework.stereotype.Component;

import com.edify.api.question.dto.AnswerOptionResponse;
import com.edify.api.question.dto.QuestionResponse;

@Component
public class QuestionMapper {

    public QuestionResponse toResponse(Question question) {
        return new QuestionResponse(
                question.getId(),
                question.getPrompt(),
                question.getExplanation(),
                question.getOptions().stream()
                        .map(option -> new AnswerOptionResponse(option.getId(), option.getLabel(), option.getText()))
                        .toList());
    }
}
