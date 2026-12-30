package com.edify.api.content;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.common.PublishStatus;
import com.edify.api.content.dto.QuizContentRequest;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.quiz.Quiz;
import com.edify.api.quiz.QuizMapper;
import com.edify.api.quiz.QuizRepository;
import com.edify.api.quiz.dto.QuizResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/quiz")
@Validated
public class AdminQuizController {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final QuizMapper quizMapper;
    private final QuestionContentService questionContentService;

    public AdminQuizController(
            QuizRepository quizRepository,
            QuestionRepository questionRepository,
            QuizMapper quizMapper,
            QuestionContentService questionContentService) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.quizMapper = quizMapper;
        this.questionContentService = questionContentService;
    }

    @GetMapping
    public List<QuizResponse> list() {
        return quizRepository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuizResponse create(@Valid @RequestBody QuizContentRequest request) {
        questionContentService.validateRequiredQuestions(request.questions());
        Quiz quiz = quizRepository.save(new Quiz(
                request.title(),
                request.skill(),
                request.topic(),
                request.level(),
                request.description(),
                PublishStatus.DRAFT));
        quiz.updateAccessLabel(request.accessLabel());
        questionContentService.replaceQuestions(QuestionOwnerType.QUIZ, quiz.getId(), request.questions());
        return toResponse(quiz);
    }

    @PutMapping("/{id}")
    public QuizResponse update(@PathVariable Long id, @Valid @RequestBody QuizContentRequest request) {
        questionContentService.validateRequiredQuestions(request.questions());
        Quiz quiz = quizRepository.findById(id).orElseThrow();
        ensureDraft(quiz.getPublishStatus());
        quiz.updateDraft(request.title(), request.skill(), request.topic(), request.level(), request.description());
        quiz.updateAccessLabel(request.accessLabel());
        questionContentService.replaceQuestions(QuestionOwnerType.QUIZ, id, request.questions());
        return toResponse(quiz);
    }

    private QuizResponse toResponse(Quiz quiz) {
        var questions = questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(
                QuestionOwnerType.QUIZ,
                quiz.getId());
        return quizMapper.toResponse(quiz, questions);
    }

    private void ensureDraft(PublishStatus status) {
        if (status != PublishStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft content can be updated");
        }
    }
}
