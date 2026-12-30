package com.edify.api.quiz;

import java.util.List;

import org.springframework.stereotype.Component;

import com.edify.api.question.Question;
import com.edify.api.question.QuestionMapper;
import com.edify.api.quiz.dto.QuizResponse;
import com.edify.api.quiz.dto.QuizSummaryResponse;

@Component
public class QuizMapper {

    private final QuestionMapper questionMapper;

    public QuizMapper(QuestionMapper questionMapper) {
        this.questionMapper = questionMapper;
    }

    public QuizSummaryResponse toSummary(Quiz quiz) {
        return new QuizSummaryResponse(
                quiz.getId(),
                quiz.getTitle(),
                quiz.getSkill(),
                quiz.getTopic(),
                quiz.getLevel(),
                quiz.getAccessLabel(),
                quiz.getPublishStatus());
    }

    public QuizResponse toResponse(Quiz quiz, List<Question> questions) {
        return new QuizResponse(
                quiz.getId(),
                quiz.getTitle(),
                quiz.getSkill(),
                quiz.getTopic(),
                quiz.getLevel(),
                quiz.getDescription(),
                quiz.getAccessLabel(),
                quiz.getPublishStatus(),
                questions.stream().map(questionMapper::toResponse).toList());
    }
}
