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
import com.edify.api.content.dto.ListeningContentRequest;
import com.edify.api.listening.ListeningLesson;
import com.edify.api.listening.ListeningLessonRepository;
import com.edify.api.practice.ListeningLessonResponse;
import com.edify.api.question.QuestionMapper;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/listening")
@Validated
public class AdminListeningController {

    private final ListeningLessonRepository lessonRepository;
    private final QuestionRepository questionRepository;
    private final QuestionMapper questionMapper;
    private final QuestionContentService questionContentService;

    public AdminListeningController(
            ListeningLessonRepository lessonRepository,
            QuestionRepository questionRepository,
            QuestionMapper questionMapper,
            QuestionContentService questionContentService) {
        this.lessonRepository = lessonRepository;
        this.questionRepository = questionRepository;
        this.questionMapper = questionMapper;
        this.questionContentService = questionContentService;
    }

    @GetMapping
    public List<ListeningLessonResponse> list() {
        return lessonRepository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ListeningLessonResponse create(@Valid @RequestBody ListeningContentRequest request) {
        questionContentService.validateRequiredQuestions(request.questions());
        ListeningLesson lesson = lessonRepository.save(new ListeningLesson(
                request.title(),
                request.level(),
                request.topic(),
                request.audioUrl(),
                request.transcript(),
                PublishStatus.DRAFT));
        lesson.updateAccessLabel(request.accessLabel());
        questionContentService.replaceQuestions(QuestionOwnerType.LISTENING_LESSON, lesson.getId(), request.questions());
        return toResponse(lesson);
    }

    @PutMapping("/{id}")
    public ListeningLessonResponse update(@PathVariable Long id, @Valid @RequestBody ListeningContentRequest request) {
        questionContentService.validateRequiredQuestions(request.questions());
        ListeningLesson lesson = lessonRepository.findById(id).orElseThrow();
        ensureDraft(lesson.getPublishStatus());
        lesson.updateDraft(request.title(), request.level(), request.topic(), request.audioUrl(), request.transcript());
        lesson.updateAccessLabel(request.accessLabel());
        questionContentService.replaceQuestions(QuestionOwnerType.LISTENING_LESSON, id, request.questions());
        return toResponse(lesson);
    }

    private ListeningLessonResponse toResponse(ListeningLesson lesson) {
        var questions = questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(
                QuestionOwnerType.LISTENING_LESSON,
                lesson.getId());
        return new ListeningLessonResponse(
                lesson.getId(),
                lesson.getTitle(),
                lesson.getLevel(),
                lesson.getTopic(),
                false,
                lesson.getAccessLabel(),
                lesson.getPublishStatus(),
                lesson.getAudioUrl(),
                lesson.getTranscript(),
                questions.stream().map(questionMapper::toResponse).toList());
    }

    private void ensureDraft(PublishStatus status) {
        if (status != PublishStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft content can be updated");
        }
    }
}
