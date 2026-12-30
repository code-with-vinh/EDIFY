package com.edify.api.personalization;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.personalization.dto.BookmarkInput;
import com.edify.api.personalization.dto.BookmarkResponse;
import com.edify.api.personalization.dto.BookmarkToggleResponse;
import com.edify.api.personalization.dto.LearnerPreferenceInput;
import com.edify.api.personalization.dto.LearnerPreferenceResponse;
import com.edify.api.personalization.dto.LearningActivityResponse;
import com.edify.api.personalization.dto.RecommendationResponse;
import com.edify.api.personalization.dto.ReviewResultRequest;
import com.edify.api.personalization.dto.VocabularyReviewItemResponse;
import com.edify.api.security.CurrentUser;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/me")
@Validated
public class PersonalizationController {

    private final LearnerPreferenceService preferenceService;
    private final BookmarkService bookmarkService;
    private final VocabularyReviewService reviewService;
    private final RecommendationService recommendationService;
    private final StudyActivityService studyActivityService;

    public PersonalizationController(
            LearnerPreferenceService preferenceService,
            BookmarkService bookmarkService,
            VocabularyReviewService reviewService,
            RecommendationService recommendationService,
            StudyActivityService studyActivityService) {
        this.preferenceService = preferenceService;
        this.bookmarkService = bookmarkService;
        this.reviewService = reviewService;
        this.recommendationService = recommendationService;
        this.studyActivityService = studyActivityService;
    }

    @GetMapping("/preferences")
    public LearnerPreferenceResponse preferences(@AuthenticationPrincipal CurrentUser currentUser) {
        return preferenceService.get(currentUser.id());
    }

    @PutMapping("/preferences")
    public LearnerPreferenceResponse savePreferences(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody LearnerPreferenceInput input) {
        return preferenceService.save(currentUser.id(), input);
    }

    @PutMapping("/preferences/onboarding")
    public LearnerPreferenceResponse saveOnboardingPreferences(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody LearnerPreferenceInput input) {
        return preferenceService.save(currentUser.id(), input);
    }

    @GetMapping("/bookmarks")
    public List<BookmarkResponse> bookmarks(@AuthenticationPrincipal CurrentUser currentUser) {
        return bookmarkService.list(currentUser.id());
    }

    @PostMapping("/bookmarks")
    @ResponseStatus(HttpStatus.CREATED)
    public BookmarkResponse createBookmark(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody BookmarkInput input) {
        return bookmarkService.create(currentUser.id(), input);
    }

    @DeleteMapping("/bookmarks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBookmark(@AuthenticationPrincipal CurrentUser currentUser, @PathVariable Long id) {
        bookmarkService.delete(currentUser.id(), id);
    }

    @PostMapping("/vocabularies/{vocabularyId}/bookmark/toggle")
    public BookmarkToggleResponse toggleVocabularyBookmark(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long vocabularyId) {
        return bookmarkService.toggleVocabulary(currentUser.id(), vocabularyId);
    }

    @GetMapping("/activities")
    public List<LearningActivityResponse> activities(@AuthenticationPrincipal CurrentUser currentUser) {
        return studyActivityService.recent(currentUser.id());
    }

    @GetMapping("/vocabulary-review")
    public List<VocabularyReviewItemResponse> dueReview(@AuthenticationPrincipal CurrentUser currentUser) {
        return reviewService.due(currentUser.id());
    }

    @PostMapping("/vocabulary-review/{id}/result")
    public VocabularyReviewItemResponse recordReview(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody ReviewResultRequest request) {
        return reviewService.record(currentUser.id(), id, request.result());
    }

    @GetMapping("/recommendations")
    public RecommendationResponse recommendations(@AuthenticationPrincipal CurrentUser currentUser) {
        return recommendationService.recommendations(currentUser.id());
    }

}
