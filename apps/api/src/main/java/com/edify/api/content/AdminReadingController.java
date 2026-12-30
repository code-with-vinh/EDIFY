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
import com.edify.api.content.dto.ReadingContentRequest;
import com.edify.api.practice.ReadingLessonResponse;
import com.edify.api.question.QuestionMapper;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.reading.ReadingLesson;
import com.edify.api.reading.ReadingLessonRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/reading")
@Validated
public class AdminReadingController {

    private final ReadingLessonRepository lessonRepository;
    private final QuestionRepository questionRepository;
    private final QuestionMapper questionMapper;
    private final QuestionContentService questionContentService;

    public AdminReadingController(
            ReadingLessonRepository lessonRepository,
            QuestionRepository questionRepository,
            QuestionMapper questionMapper,
            QuestionContentService questionContentService) {
        this.lessonRepository = lessonRepository;
        this.questionRepository = questionRepository;
        this.questionMapper = questionMapper;
        this.questionContentService = questionContentService;
    }

    @GetMapping
    public List<ReadingLessonResponse> list() {
        return lessonRepository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReadingLessonResponse create(@Valid @RequestBody ReadingContentRequest request) {
        questionContentService.validateRequiredQuestions(request.questions());
        ReadingLesson lesson = lessonRepository.save(new ReadingLesson(
                request.title(),
                request.level(),
                request.topic(),
                request.passageContent(),
                PublishStatus.DRAFT));
        lesson.updateAccessLabel(request.accessLabel());
        questionContentService.replaceQuestions(QuestionOwnerType.READING_LESSON, lesson.getId(), request.questions());
        return toResponse(lesson);
    }

    @PutMapping("/{id}")
    public ReadingLessonResponse update(@PathVariable Long id, @Valid @RequestBody ReadingContentRequest request) {
        questionContentService.validateRequiredQuestions(request.questions());
        ReadingLesson lesson = lessonRepository.findById(id).orElseThrow();
        ensureDraft(lesson.getPublishStatus());
        lesson.updateDraft(request.title(), request.level(), request.topic(), request.passageContent());
        lesson.updateAccessLabel(request.accessLabel());
        questionContentService.replaceQuestions(QuestionOwnerType.READING_LESSON, id, request.questions());
        return toResponse(lesson);
    }

    private ReadingLessonResponse toResponse(ReadingLesson lesson) {
        var questions = questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(
                QuestionOwnerType.READING_LESSON,
                lesson.getId());
        return new ReadingLessonResponse(
                lesson.getId(),
                lesson.getTitle(),
                lesson.getLevel(),
                lesson.getTopic(),
                false,
                lesson.getAccessLabel(),
                lesson.getPublishStatus(),
                lesson.getPassageContent(),
                questions.stream().map(questionMapper::toResponse).toList());
    }

    private void ensureDraft(PublishStatus status) {
        if (status != PublishStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft content can be updated");
        }
    }
}
