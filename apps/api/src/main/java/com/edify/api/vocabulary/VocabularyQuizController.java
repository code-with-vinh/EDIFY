package com.edify.api.vocabulary;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.security.CurrentUser;
import com.edify.api.vocabulary.dto.RetryWrongWordsRequest;
import com.edify.api.vocabulary.dto.SaveVocabularyQuizAnswerRequest;
import com.edify.api.vocabulary.dto.VocabularyQuizAvailableCountResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizOptionsResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizResultResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizSessionResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizSettingsRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/me/vocabulary-quiz")
@Validated
public class VocabularyQuizController {

    private final VocabularyQuizPracticeService practiceService;

    public VocabularyQuizController(VocabularyQuizPracticeService practiceService) {
        this.practiceService = practiceService;
    }

    @GetMapping("/options")
    public VocabularyQuizOptionsResponse options(@AuthenticationPrincipal CurrentUser currentUser) {
        return practiceService.options(currentUser.id());
    }

    @PostMapping("/available-count")
    public VocabularyQuizAvailableCountResponse availableCount(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody VocabularyQuizSettingsRequest request) {
        return practiceService.availableCount(currentUser.id(), request);
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public VocabularyQuizSessionResponse create(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody VocabularyQuizSettingsRequest request) {
        return practiceService.create(currentUser.id(), request);
    }

    @GetMapping("/sessions/{sessionId}")
    public VocabularyQuizSessionResponse get(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long sessionId) {
        return practiceService.get(currentUser.id(), sessionId);
    }

    @PostMapping("/sessions/{sessionId}/questions/{questionId}/answer")
    public VocabularyQuizSessionResponse answer(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long sessionId,
            @PathVariable Long questionId,
            @Valid @RequestBody SaveVocabularyQuizAnswerRequest request) {
        return practiceService.answer(currentUser.id(), sessionId, questionId, request);
    }

    @PostMapping("/sessions/{sessionId}/submit")
    public VocabularyQuizResultResponse submit(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long sessionId) {
        return practiceService.submit(currentUser.id(), sessionId);
    }

    @GetMapping("/sessions/{sessionId}/result")
    public VocabularyQuizResultResponse result(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long sessionId) {
        return practiceService.result(currentUser.id(), sessionId);
    }

    @PostMapping("/sessions/{sessionId}/retry-wrong")
    @ResponseStatus(HttpStatus.CREATED)
    public VocabularyQuizSessionResponse retryWrong(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long sessionId,
            @RequestBody(required = false) RetryWrongWordsRequest request) {
        return practiceService.retryWrong(currentUser.id(), sessionId, request);
    }
}
