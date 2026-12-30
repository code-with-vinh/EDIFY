package com.edify.api.vocabulary;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.PublishStatus;
import com.edify.api.exception.StateConflictException;
import com.edify.api.personalization.BookmarkRepository;
import com.edify.api.personalization.LearningActivityType;
import com.edify.api.personalization.LearningModule;
import com.edify.api.personalization.PersonalizationContentType;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.personalization.VocabularyReviewService;
import com.edify.api.currency.RewardOutcome;
import com.edify.api.currency.RewardService;
import com.edify.api.ranking.RankingActivityType;
import com.edify.api.ranking.SourceType;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.dto.CreateVocabularySessionRequest;
import com.edify.api.vocabulary.dto.VocabularySessionAvailabilityResponse;
import com.edify.api.vocabulary.dto.VocabularySessionResponse;

@Service
public class VocabularyLearningSessionService {

    private final VocabularyLearningSessionRepository sessionRepository;
    private final VocabularyLearningSessionItemRepository itemRepository;
    private final VocabularyItemRepository vocabularyItemRepository;
    private final VocabularyProgressRepository vocabularyProgressRepository;
    private final VocabularyReviewStateRepository reviewStateRepository;
    private final VocabularyReviewStateService reviewStateService;
    private final VocabularyAccessService vocabularyAccessService;
    private final VocabularyReviewService vocabularyReviewService;
    private final BookmarkRepository bookmarkRepository;
    private final StudyActivityService studyActivityService;
    private final UserRepository userRepository;
    private final RewardService rewardService;

    public VocabularyLearningSessionService(
            VocabularyLearningSessionRepository sessionRepository,
            VocabularyLearningSessionItemRepository itemRepository,
            VocabularyItemRepository vocabularyItemRepository,
            VocabularyProgressRepository vocabularyProgressRepository,
            VocabularyReviewStateRepository reviewStateRepository,
            VocabularyReviewStateService reviewStateService,
            VocabularyAccessService vocabularyAccessService,
            VocabularyReviewService vocabularyReviewService,
            BookmarkRepository bookmarkRepository,
            StudyActivityService studyActivityService,
            UserRepository userRepository,
            RewardService rewardService) {
        this.sessionRepository = sessionRepository;
        this.itemRepository = itemRepository;
        this.vocabularyItemRepository = vocabularyItemRepository;
        this.vocabularyProgressRepository = vocabularyProgressRepository;
        this.reviewStateRepository = reviewStateRepository;
        this.reviewStateService = reviewStateService;
        this.vocabularyAccessService = vocabularyAccessService;
        this.vocabularyReviewService = vocabularyReviewService;
        this.bookmarkRepository = bookmarkRepository;
        this.studyActivityService = studyActivityService;
        this.userRepository = userRepository;
        this.rewardService = rewardService;
    }

    @Transactional
    public VocabularySessionResponse create(UUID userId, CreateVocabularySessionRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        List<VocabularyItem> selected = selectItems(userId, request).stream()
                .limit(request.wordCount())
                .toList();
        if (selected.isEmpty()) {
            throw new IllegalArgumentException("No accessible vocabulary is available for this session");
        }

        VocabularyLearningSession session = new VocabularyLearningSession(
                user,
                request.topic(),
                request.level(),
                request.wordCount(),
                selected.size(),
                request.reviewModeValue());
        for (int i = 0; i < selected.size(); i += 1) {
            session.addItem(selected.get(i), i + 1);
        }

        VocabularyLearningSession saved = sessionRepository.save(session);
        studyActivityService.record(
                userId,
                LearningActivityType.VOCABULARY_SESSION_STARTED,
                LearningModule.VOCABULARY,
                PersonalizationContentType.VOCABULARY,
                saved.getId(),
                "Vocabulary flashcards",
                "Started vocabulary flashcard session",
                null,
                "{\"wordCount\":" + selected.size() + "}");
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public VocabularySessionAvailabilityResponse availability(UUID userId, CreateVocabularySessionRequest request) {
        int available = selectItems(userId, request).size();
        return new VocabularySessionAvailabilityResponse(request.wordCount(), available, available > 0);
    }

    @Transactional(readOnly = true)
    public VocabularySessionResponse get(UUID userId, Long sessionId) {
        return toResponse(requireSession(userId, sessionId));
    }

    @Transactional
    public VocabularySessionResponse flip(UUID userId, Long sessionId, Long itemId) {
        VocabularyLearningSessionItem item = requireItem(userId, sessionId, itemId);
        requireInProgress(item.getSession());
        item.markFlipped();
        return toResponse(item.getSession());
    }

    @Transactional
    public VocabularySessionResponse recordResponse(UUID userId, Long sessionId, Long itemId, FlashcardResponse response) {
        if (response == null || !response.isNewSessionResponse()) {
            throw new IllegalArgumentException("Flashcard response must be KNOWN or UNKNOWN");
        }
        VocabularyLearningSessionItem item = requireItem(userId, sessionId, itemId);
        requireInProgress(item.getSession());
        if (item.getResponse() != null) {
            throw new StateConflictException("Flashcard response has already been saved");
        }
        item.recordResponse(response);
        reviewStateService.record(userId, item.getVocabularyItem(), response);
        rewardService.award(
                userId,
                SourceType.VOCABULARY_CARD,
                item.getVocabularyItem().getId(),
                RankingActivityType.ANSWER_VOCABULARY_CARD,
                null,
                "{\"sessionId\":" + sessionId + ",\"itemId\":" + itemId + "}");
        return toResponse(item.getSession());
    }

    @Transactional
    public VocabularySessionResponse complete(UUID userId, Long sessionId) {
        VocabularyLearningSession session = requireSession(userId, sessionId);
        requireInProgress(session);
        if (answeredCount(session) < session.getItems().size()) {
            throw new StateConflictException("All flashcards must be answered before completing the session");
        }
        session.complete();
        markPositiveResponsesLearned(userId, session);
        studyActivityService.record(
                userId,
                LearningActivityType.VOCABULARY_SESSION_COMPLETED,
                LearningModule.VOCABULARY,
                PersonalizationContentType.VOCABULARY,
                session.getId(),
                "Vocabulary flashcards",
                "Completed vocabulary flashcard session",
                null,
                "{\"answeredCount\":" + answeredCount(session) + "}");
        RewardOutcome reward = rewardService.awardAndReport(
                userId,
                SourceType.VOCABULARY_SESSION,
                session.getId(),
                RankingActivityType.COMPLETE_VOCABULARY_SESSION,
                null,
                "{\"answeredCount\":" + answeredCount(session) + "}");
        VocabularySessionResponse response = toResponse(session);
        return new VocabularySessionResponse(
                response.id(),
                response.topic(),
                response.level(),
                response.requestedWordCount(),
                response.actualWordCount(),
                response.reviewMode(),
                response.status(),
                response.startedAt(),
                response.completedAt(),
                response.items(),
                reward.xpEarned(),
                reward.nonLaEarned()
        );
    }

    @Transactional
    public VocabularySessionResponse cancel(UUID userId, Long sessionId) {
        VocabularyLearningSession session = requireSession(userId, sessionId);
        requireInProgress(session);
        session.cancel();
        return toResponse(session);
    }

    private List<VocabularyItem> selectItems(UUID userId, CreateVocabularySessionRequest request) {
        VocabularyFlashcardSource source = request.wordSourceOrDefault();
        java.util.Set<Long> learnedIds = vocabularyProgressRepository.findByUserId(userId).stream()
                .map(VocabularyProgress::getVocabularyItemId)
                .collect(java.util.stream.Collectors.toSet());
        java.util.Set<Long> reviewIds = reviewStateRepository.findByUserId(userId).stream()
                .map(state -> state.getVocabularyItem().getId())
                .collect(java.util.stream.Collectors.toSet());
        java.util.Set<Long> bookmarkedIds = bookmarkRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(bookmark -> bookmark.getContentType() == PersonalizationContentType.VOCABULARY)
                .map(com.edify.api.personalization.Bookmark::getContentId)
                .collect(java.util.stream.Collectors.toSet());

        return vocabularyItemRepository.findByPublishStatusOrderBySortOrderAscIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(item -> vocabularyAccessService.isAccessible(userId, item))
                .filter(item -> matches(request.topic(), item.getTopic()))
                .filter(item -> matches(request.level(), item.getLevel()))
                .filter(item -> matchesSource(source, item, learnedIds, reviewIds, bookmarkedIds, request.reviewModeValue()))
                .sorted(Comparator.comparing(VocabularyItem::getId))
                .toList();
    }

    private boolean matchesSource(
            VocabularyFlashcardSource source,
            VocabularyItem item,
            java.util.Set<Long> learnedIds,
            java.util.Set<Long> reviewIds,
            java.util.Set<Long> bookmarkedIds,
            boolean legacyReviewMode) {
        return switch (source) {
            case BOOKMARKED_WORDS -> bookmarkedIds.contains(item.getId());
            case LEARNED_WORDS -> learnedIds.contains(item.getId());
            case REVIEW_WORDS -> reviewIds.contains(item.getId());
            case ALL_ACCESSIBLE_WORDS -> true;
            case NEW_WORDS -> !learnedIds.contains(item.getId()) && (legacyReviewMode || !reviewIds.contains(item.getId()));
        };
    }

    private VocabularyLearningSession requireSession(UUID userId, Long sessionId) {
        return sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Vocabulary learning session was not found"));
    }

    private VocabularyLearningSessionItem requireItem(UUID userId, Long sessionId, Long itemId) {
        VocabularyLearningSessionItem item = itemRepository.findById(itemId)
                .filter(candidate -> candidate.getSession().getId().equals(sessionId))
                .filter(candidate -> candidate.getSession().getUser().getId().equals(userId))
                .orElseThrow(() -> new IllegalArgumentException("Vocabulary learning session item was not found"));
        return item;
    }

    private void requireInProgress(VocabularyLearningSession session) {
        if (session.getStatus() != VocabularyLearningSessionStatus.IN_PROGRESS) {
            throw new StateConflictException("Vocabulary learning session is not in progress");
        }
    }

    private void markPositiveResponsesLearned(UUID userId, VocabularyLearningSession session) {
        User user = session.getUser();
        session.getItems().stream()
                .filter(item -> item.getResponse() != null && item.getResponse().isKnownLike())
                .map(VocabularyLearningSessionItem::getVocabularyItem)
                .filter(item -> !vocabularyProgressRepository.existsByUserIdAndVocabularyItem_Id(userId, item.getId()))
                .forEach(item -> {
                    vocabularyProgressRepository.save(new VocabularyProgress(user, item));
                    vocabularyReviewService.scheduleLearned(user, item);
                });
    }

    private long answeredCount(VocabularyLearningSession session) {
        return session.getItems().stream()
                .filter(item -> item.getResponse() != null)
                .count();
    }

    private VocabularySessionResponse toResponse(VocabularyLearningSession session) {
        return new VocabularySessionResponse(
                session.getId(),
                session.getTopic(),
                session.getLevel(),
                session.getRequestedWordCount(),
                session.getActualWordCount(),
                session.isReviewMode(),
                session.getStatus(),
                session.getStartedAt(),
                session.getCompletedAt(),
                session.getItems().stream()
                        .sorted(Comparator.comparingInt(VocabularyLearningSessionItem::getItemOrder))
                        .map(this::toItemResponse)
                        .toList());
    }

    private VocabularySessionResponse.ItemResponse toItemResponse(VocabularyLearningSessionItem item) {
        VocabularyItem vocabulary = item.getVocabularyItem();
        return new VocabularySessionResponse.ItemResponse(
                item.getId(),
                vocabulary.getId(),
                vocabulary.getWord(),
                item.isFlipped() ? vocabulary.getMeaning() : null,
                item.isFlipped() ? vocabulary.getPronunciationText() : null,
                item.isFlipped() ? vocabulary.getExampleSentence() : null,
                vocabulary.getTopic(),
                vocabulary.getLevel(),
                item.getItemOrder(),
                item.isFlipped(),
                item.getResponse(),
                item.getAnsweredAt());
    }

    private boolean matches(String expected, String actual) {
        return expected == null
                || expected.isBlank()
                || (actual != null && actual.toLowerCase(Locale.ROOT).equals(expected.toLowerCase(Locale.ROOT)));
    }
}
