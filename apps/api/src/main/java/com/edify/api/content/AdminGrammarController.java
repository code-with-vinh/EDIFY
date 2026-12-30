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
import com.edify.api.content.dto.GrammarContentRequest;
import com.edify.api.grammar.GrammarLesson;
import com.edify.api.grammar.GrammarLessonMapper;
import com.edify.api.grammar.GrammarLessonRepository;
import com.edify.api.grammar.dto.GrammarLessonResponse;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/grammar")
@Validated
public class AdminGrammarController {

    private final GrammarLessonRepository grammarLessonRepository;
    private final QuestionRepository questionRepository;
    private final GrammarLessonMapper grammarLessonMapper;
    private final QuestionContentService questionContentService;

    public AdminGrammarController(
            GrammarLessonRepository grammarLessonRepository,
            QuestionRepository questionRepository,
            GrammarLessonMapper grammarLessonMapper,
            QuestionContentService questionContentService) {
        this.grammarLessonRepository = grammarLessonRepository;
        this.questionRepository = questionRepository;
        this.grammarLessonMapper = grammarLessonMapper;
        this.questionContentService = questionContentService;
    }

    @GetMapping
    public List<GrammarLessonResponse> list() {
        return grammarLessonRepository.findAll(Sort.by("id")).stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GrammarLessonResponse create(@Valid @RequestBody GrammarContentRequest request) {
        GrammarLesson lesson = grammarLessonRepository.save(new GrammarLesson(
                request.title(),
                request.level(),
                request.topic(),
                request.explanationBlocks(),
                request.examples() == null ? List.of() : request.examples(),
                PublishStatus.DRAFT));
        lesson.updateAccessLabel(request.accessLabel());
        questionContentService.replaceQuestions(QuestionOwnerType.GRAMMAR_LESSON, lesson.getId(), request.questions());
        return toResponse(lesson);
    }

    @PutMapping("/{id}")
    public GrammarLessonResponse update(@PathVariable Long id, @Valid @RequestBody GrammarContentRequest request) {
        GrammarLesson lesson = grammarLessonRepository.findById(id).orElseThrow();
        ensureDraft(lesson.getPublishStatus());
        lesson.updateDraft(
                request.title(),
                request.level(),
                request.topic(),
                request.explanationBlocks(),
                request.examples() == null ? List.of() : request.examples());
        lesson.updateAccessLabel(request.accessLabel());
        questionContentService.replaceQuestions(QuestionOwnerType.GRAMMAR_LESSON, id, request.questions());
        return toResponse(lesson);
    }

    private GrammarLessonResponse toResponse(GrammarLesson lesson) {
        var questions = questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(
                QuestionOwnerType.GRAMMAR_LESSON,
                lesson.getId());
        return grammarLessonMapper.toResponse(lesson, false, questions);
    }

    private void ensureDraft(PublishStatus status) {
        if (status != PublishStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft content can be updated");
        }
    }
}
