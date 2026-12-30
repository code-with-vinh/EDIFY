package com.edify.api.listening;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.practice.ListeningLessonResponse;
import com.edify.api.practice.ListeningLessonService;
import com.edify.api.practice.PracticeLessonSummaryResponse;
import com.edify.api.question.dto.AttemptRequest;
import com.edify.api.question.dto.AttemptResponse;
import com.edify.api.security.CurrentUser;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/listening-lessons")
@Validated
public class ListeningLessonController {

    private final ListeningLessonService lessonService;

    public ListeningLessonController(ListeningLessonService lessonService) {
        this.lessonService = lessonService;
    }

    @GetMapping
    public List<PracticeLessonSummaryResponse> list(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String topic) {
        return lessonService.list(currentUser.id(), level, topic);
    }

    @GetMapping("/{id}")
    public ListeningLessonResponse get(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id) {
        return lessonService.get(currentUser.id(), id);
    }

    @PostMapping("/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResponse submitAttempt(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody AttemptRequest request) {
        return lessonService.submitAttempt(currentUser.id(), id, request);
    }
}
