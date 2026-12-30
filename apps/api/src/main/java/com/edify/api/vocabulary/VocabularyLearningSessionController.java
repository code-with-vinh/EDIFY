package com.edify.api.vocabulary;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.security.CurrentUser;
import com.edify.api.vocabulary.dto.CreateVocabularySessionRequest;
import com.edify.api.vocabulary.dto.FlashcardResponseRequest;
import com.edify.api.vocabulary.dto.VocabularySessionAvailabilityResponse;
import com.edify.api.vocabulary.dto.VocabularySessionResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/me/vocabulary-sessions")
@Validated
public class VocabularyLearningSessionController {

    private final VocabularyLearningSessionService sessionService;

    public VocabularyLearningSessionController(VocabularyLearningSessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping
    public VocabularySessionResponse create(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody CreateVocabularySessionRequest request) {
        return sessionService.create(currentUser.id(), request);
    }

    @PostMapping("/availability")
    public VocabularySessionAvailabilityResponse availability(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody CreateVocabularySessionRequest request) {
        return sessionService.availability(currentUser.id(), request);
    }

    @GetMapping("/{id}")
    public VocabularySessionResponse get(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id) {
        return sessionService.get(currentUser.id(), id);
    }

    @PostMapping("/{id}/items/{itemId}/flip")
    public VocabularySessionResponse flip(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id,
            @PathVariable Long itemId) {
        return sessionService.flip(currentUser.id(), id, itemId);
    }

    @PostMapping("/{id}/items/{itemId}/response")
    public VocabularySessionResponse respond(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id,
            @PathVariable Long itemId,
            @Valid @RequestBody FlashcardResponseRequest request) {
        return sessionService.recordResponse(currentUser.id(), id, itemId, request.response());
    }

    @PostMapping("/{id}/complete")
    public VocabularySessionResponse complete(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id) {
        return sessionService.complete(currentUser.id(), id);
    }

    @PostMapping("/{id}/cancel")
    public VocabularySessionResponse cancel(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id) {
        return sessionService.cancel(currentUser.id(), id);
    }
}
