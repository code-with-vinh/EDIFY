package com.edify.api.grammar;

import java.util.List;

import org.springframework.stereotype.Component;

import com.edify.api.grammar.dto.GrammarLessonResponse;
import com.edify.api.grammar.dto.GrammarLessonSummaryResponse;
import com.edify.api.question.Question;
import com.edify.api.question.QuestionMapper;

@Component
public class GrammarLessonMapper {

    private final QuestionMapper questionMapper;

    public GrammarLessonMapper(QuestionMapper questionMapper) {
        this.questionMapper = questionMapper;
    }

    public GrammarLessonSummaryResponse toSummary(GrammarLesson lesson, boolean completed) {
        return new GrammarLessonSummaryResponse(
                lesson.getId(),
                lesson.getTitle(),
                lesson.getLevel(),
                lesson.getTopic(),
                completed,
                lesson.getAccessLabel(),
                lesson.getPublishStatus());
    }

    public GrammarLessonResponse toResponse(GrammarLesson lesson, boolean completed, List<Question> questions) {
        return new GrammarLessonResponse(
                lesson.getId(),
                lesson.getTitle(),
                lesson.getLevel(),
                lesson.getTopic(),
                completed,
                lesson.getAccessLabel(),
                lesson.getPublishStatus(),
                lesson.getExplanationBlocks(),
                lesson.getExamples(),
                questions.stream().map(questionMapper::toResponse).toList());
    }
}
