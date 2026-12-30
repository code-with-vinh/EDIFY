package com.edify.api.personalization;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.grammar.GrammarLessonRepository;
import com.edify.api.listening.ListeningLessonRepository;
import com.edify.api.personalization.dto.RecommendationItemResponse;
import com.edify.api.personalization.dto.RecommendationResponse;
import com.edify.api.quiz.QuizRepository;
import com.edify.api.reading.ReadingLessonRepository;
import com.edify.api.subscription.application.PremiumAccessService;
import com.edify.api.vocabulary.VocabularyItemRepository;
import com.edify.api.placement.PlacementService;
import com.edify.api.placement.PlacementSkill;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class RecommendationService {

    private final LearnerPreferenceRepository preferenceRepository;
    private final VocabularyReviewService reviewService;
    private final StudyActivityService activityService;
    private final PremiumAccessService premiumAccessService;
    private final VocabularyItemRepository vocabularyRepository;
    private final GrammarLessonRepository grammarRepository;
    private final ListeningLessonRepository listeningRepository;
    private final ReadingLessonRepository readingRepository;
    private final QuizRepository quizRepository;
    private PlacementService placementService;

    public RecommendationService(
            LearnerPreferenceRepository preferenceRepository,
            VocabularyReviewService reviewService,
            StudyActivityService activityService,
            PremiumAccessService premiumAccessService,
            VocabularyItemRepository vocabularyRepository,
            GrammarLessonRepository grammarRepository,
            ListeningLessonRepository listeningRepository,
            ReadingLessonRepository readingRepository,
            QuizRepository quizRepository) {
        this.preferenceRepository = preferenceRepository;
        this.reviewService = reviewService;
        this.activityService = activityService;
        this.premiumAccessService = premiumAccessService;
        this.vocabularyRepository = vocabularyRepository;
        this.grammarRepository = grammarRepository;
        this.listeningRepository = listeningRepository;
        this.readingRepository = readingRepository;
        this.quizRepository = quizRepository;
    }

    @Transactional(readOnly = true)
    public RecommendationResponse recommendations(UUID userId) {
        LearnerPreference preference = preferenceRepository.findByUserId(userId).orElse(null);
        boolean premiumActive = premiumAccessService.hasActivePremium(userId);
        List<RecommendationItemResponse> items = new ArrayList<>();

        reviewService.due(userId).stream().limit(3).forEach(item -> items.add(new RecommendationItemResponse(
                PersonalizationContentType.VOCABULARY,
                item.vocabularyItemId(),
                item.word(),
                "DUE_REVIEW",
                100,
                AccessLabel.FREE,
                true)));

        var placement = placementService == null ? null : placementService.activeSummary(userId);
        List<LearningGoal> focusAreas = preference == null
                ? List.of(LearningGoal.COMMUNICATION)
                : preference.getFocusAreas();
        if (placement != null && !placement.weakSkills().isEmpty()) {
            addWeakSkillRecommendation(userId, premiumActive, items, placement.weakSkills().getFirst());
        }
        focusAreas.forEach(focus -> addFocusRecommendation(userId, premiumActive, items, focus));

        vocabularyRepository.findByPublishStatusOrderBySortOrderAscIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(item -> item.getAccessLabel() == AccessLabel.FREE || premiumActive)
                .limit(premiumActive ? 5 : 2)
                .forEach(item -> items.add(new RecommendationItemResponse(
                        PersonalizationContentType.VOCABULARY,
                        item.getId(),
                        item.getWord(),
                        premiumActive ? "LEVEL_MATCH" : "BASIC_PLAN",
                        50,
                        item.getAccessLabel(),
                        true)));

        return new RecommendationResponse(
                premiumActive,
                Map.of(
                        "level", placement != null ? placement.overallLevel().name() : preference == null ? "A1" : preference.getLevel().name(),
                        "goal", preference == null ? "COMMUNICATION" : preference.getGoal().name(),
                        "focusAreas", preference == null
                                ? List.of("COMMUNICATION")
                                : focusAreas.stream().map(Enum::name).toList()),
                activityService.targetProgress(userId, preference),
                activityService.currentStreak(userId),
                placement != null && !placement.weakSkills().isEmpty()
                        ? placement.weakSkills().getFirst().name()
                        : focusAreas.isEmpty() ? null : moduleLabel(focusAreas.getFirst()),
                items);
    }

    @Autowired(required = false)
    void setPlacementService(PlacementService placementService) {
        this.placementService = placementService;
    }

    private void addWeakSkillRecommendation(
            UUID userId,
            boolean premiumActive,
            List<RecommendationItemResponse> items,
            PlacementSkill skill) {
        switch (skill) {
            case VOCABULARY -> {
                // Vocabulary level-matched items are appended below.
            }
            case GRAMMAR -> addFocusRecommendation(userId, premiumActive, items, LearningGoal.GRAMMAR_IMPROVEMENT);
            case READING -> addFocusRecommendation(userId, premiumActive, items, LearningGoal.READING_IMPROVEMENT);
            case LISTENING -> addFocusRecommendation(userId, premiumActive, items, LearningGoal.LISTENING_IMPROVEMENT);
        }
    }

    private void addFocusRecommendation(
            UUID userId,
            boolean premiumActive,
            List<RecommendationItemResponse> items,
            LearningGoal focus) {
        switch (focus) {
            case GRAMMAR_IMPROVEMENT -> grammarRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                    .filter(item -> item.getAccessLabel() == AccessLabel.FREE || premiumActive)
                    .findFirst()
                    .ifPresent(item -> items.add(new RecommendationItemResponse(
                            PersonalizationContentType.GRAMMAR,
                            item.getId(),
                            item.getTitle(),
                            "FOCUS_GRAMMAR",
                            80,
                            item.getAccessLabel(),
                            premiumAccessService.canAccess(userId, item.getAccessLabel()))));
            case LISTENING_IMPROVEMENT, COMMUNICATION, SPEAKING_SHADOWING -> listeningRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                    .filter(item -> item.getAccessLabel() == AccessLabel.FREE || premiumActive)
                    .findFirst()
                    .ifPresent(item -> items.add(new RecommendationItemResponse(
                            PersonalizationContentType.LISTENING,
                            item.getId(),
                            item.getTitle(),
                            "FOCUS_LISTENING",
                            80,
                            item.getAccessLabel(),
                            premiumAccessService.canAccess(userId, item.getAccessLabel()))));
            case READING_IMPROVEMENT -> readingRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                    .filter(item -> item.getAccessLabel() == AccessLabel.FREE || premiumActive)
                    .findFirst()
                    .ifPresent(item -> items.add(new RecommendationItemResponse(
                            PersonalizationContentType.READING,
                            item.getId(),
                            item.getTitle(),
                            "FOCUS_READING",
                            80,
                            item.getAccessLabel(),
                            premiumAccessService.canAccess(userId, item.getAccessLabel()))));
            case EXAM_PREPARATION -> quizRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                    .filter(item -> item.getAccessLabel() == AccessLabel.FREE || premiumActive)
                    .findFirst()
                    .ifPresent(item -> items.add(new RecommendationItemResponse(
                            PersonalizationContentType.QUIZ,
                            item.getId(),
                            item.getTitle(),
                            "FOCUS_EXAM",
                            80,
                            item.getAccessLabel(),
                            premiumAccessService.canAccess(userId, item.getAccessLabel()))));
            case VOCABULARY_IMPROVEMENT -> {
                // Vocabulary recommendations are filled below after focus-specific modules.
            }
        }
    }

    private String moduleLabel(LearningGoal focus) {
        return switch (focus) {
            case GRAMMAR_IMPROVEMENT -> "GRAMMAR";
            case LISTENING_IMPROVEMENT, COMMUNICATION, SPEAKING_SHADOWING -> "LISTENING";
            case READING_IMPROVEMENT -> "READING";
            case EXAM_PREPARATION -> "QUIZ";
            case VOCABULARY_IMPROVEMENT -> "VOCABULARY";
        };
    }
}
