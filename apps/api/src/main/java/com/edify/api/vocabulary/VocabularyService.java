package com.edify.api.vocabulary;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.content.PublishedContentPolicy;
import com.edify.api.personalization.BookmarkRepository;
import com.edify.api.personalization.LearningActivityType;
import com.edify.api.personalization.LearningModule;
import com.edify.api.personalization.PersonalizationContentType;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.personalization.StudyActivityType;
import com.edify.api.personalization.VocabularyReviewService;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.dto.VocabularyFilterOptionsResponse;
import com.edify.api.vocabulary.dto.VocabularyItemResponse;
import com.edify.api.vocabulary.dto.VocabularyPageResponse;

@Service
public class VocabularyService {

    private final VocabularyItemRepository vocabularyItemRepository;
    private final VocabularyProgressRepository vocabularyProgressRepository;
    private final UserRepository userRepository;
    private final VocabularyMapper mapper;
    private final PublishedContentPolicy publishedContentPolicy;
    private final VocabularyAccessService vocabularyAccessService;
    private final VocabularyReviewService vocabularyReviewService;
    private final StudyActivityService studyActivityService;
    private final BookmarkRepository bookmarkRepository;

    public VocabularyService(
            VocabularyItemRepository vocabularyItemRepository,
            VocabularyProgressRepository vocabularyProgressRepository,
            UserRepository userRepository,
            VocabularyMapper mapper,
            PublishedContentPolicy publishedContentPolicy,
            VocabularyAccessService vocabularyAccessService,
            VocabularyReviewService vocabularyReviewService,
            StudyActivityService studyActivityService,
            BookmarkRepository bookmarkRepository) {
        this.vocabularyItemRepository = vocabularyItemRepository;
        this.vocabularyProgressRepository = vocabularyProgressRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.publishedContentPolicy = publishedContentPolicy;
        this.vocabularyAccessService = vocabularyAccessService;
        this.vocabularyReviewService = vocabularyReviewService;
        this.studyActivityService = studyActivityService;
        this.bookmarkRepository = bookmarkRepository;
    }

    @Transactional(readOnly = true)
    public List<VocabularyItemResponse> list(UUID userId, String level, String topic, Boolean learned) {
        return list(userId, level, topic, learned, null);
    }

    @Transactional(readOnly = true)
    public List<VocabularyItemResponse> list(UUID userId, String level, String topic, Boolean learned, AccessLabel accessType) {
        Set<Long> learnedIds = vocabularyProgressRepository.findByUserId(userId).stream()
                .map(VocabularyProgress::getVocabularyItemId)
                .collect(Collectors.toSet());
        Set<Long> bookmarkedIds = bookmarkRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(bookmark -> bookmark.getContentType() == PersonalizationContentType.VOCABULARY)
                .map(bookmark -> bookmark.getContentId())
                .collect(Collectors.toSet());
        return vocabularyItemsForAccessType(accessType)
                .stream()
                .filter(item -> publishedContentPolicy.isLearnerVisible(item.getPublishStatus()))
                .filter(item -> matches(level, item.getLevel()))
                .filter(item -> matches(topic, item.getTopic()))
                .filter(item -> learned == null || learnedIds.contains(item.getId()) == learned)
                .map(item -> mapper.toResponse(
                        item,
                        learnedIds.contains(item.getId()),
                        bookmarkedIds.contains(item.getId()),
                        vocabularyAccessService.isAccessible(userId, item)))
                .toList();
    }

    @Transactional(readOnly = true)
    public VocabularyPageResponse page(
            UUID userId,
            String level,
            String topic,
            Boolean learned,
            AccessLabel accessType,
            int page,
            int size) {
        int normalizedPage = Math.max(page, 0);
        int normalizedSize = Math.min(Math.max(size, 1), 50);
        var pageResult = vocabularyItemRepository.searchPublished(
                userId,
                PublishStatus.PUBLISHED,
                normalize(level),
                normalize(topic),
                learned,
                accessType,
                PageRequest.of(normalizedPage, normalizedSize));
        Set<Long> itemIds = pageResult.getContent().stream()
                .map(VocabularyItem::getId)
                .collect(Collectors.toSet());
        Set<Long> learnedIds = itemIds.isEmpty()
                ? Set.of()
                : vocabularyProgressRepository.findByUserIdAndVocabularyItem_IdIn(userId, itemIds).stream()
                        .map(VocabularyProgress::getVocabularyItemId)
                        .collect(Collectors.toSet());
        Set<Long> bookmarkedIds = itemIds.isEmpty()
                ? Set.of()
                : bookmarkRepository.findByUserIdAndContentTypeAndContentIdIn(
                                userId,
                                PersonalizationContentType.VOCABULARY,
                                itemIds)
                        .stream()
                        .map(bookmark -> bookmark.getContentId())
                        .collect(Collectors.toSet());

        List<VocabularyItemResponse> content = pageResult.getContent().stream()
                .map(item -> mapper.toResponse(
                        item,
                        learnedIds.contains(item.getId()),
                        bookmarkedIds.contains(item.getId()),
                        vocabularyAccessService.isAccessible(userId, item)))
                .toList();

        return new VocabularyPageResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                pageResult.isFirst(),
                pageResult.isLast());
    }

    @Transactional(readOnly = true)
    public VocabularyFilterOptionsResponse filterOptions(UUID userId) {
        Set<AccessLabel> accessLabels = vocabularyAccessService.hasPremium(userId)
                ? Set.of(AccessLabel.FREE, AccessLabel.PREMIUM)
                : Set.of(AccessLabel.FREE);
        return new VocabularyFilterOptionsResponse(
                vocabularyItemRepository.findDistinctLevels(PublishStatus.PUBLISHED, accessLabels),
                vocabularyItemRepository.findDistinctTopics(PublishStatus.PUBLISHED, accessLabels));
    }

    @Transactional
    public VocabularyItemResponse getDetail(UUID userId, Long vocabularyItemId) {
        VocabularyItem item = vocabularyAccessService.requireAccessible(userId, vocabularyItemId);
        boolean learned = vocabularyProgressRepository.existsByUserIdAndVocabularyItem_Id(userId, vocabularyItemId);
        boolean bookmarked = bookmarkRepository.existsByUserIdAndContentTypeAndContentId(
                userId,
                PersonalizationContentType.VOCABULARY,
                vocabularyItemId);
        studyActivityService.record(
                userId,
                LearningActivityType.VOCABULARY_VIEWED,
                LearningModule.VOCABULARY,
                PersonalizationContentType.VOCABULARY,
                item.getId(),
                item.getWord(),
                "Viewed vocabulary: " + item.getWord(),
                null,
                null);
        return mapper.toResponse(item, learned, bookmarked, true);
    }

    @Transactional
    public void markLearned(UUID userId, Long vocabularyItemId) {
        if (vocabularyProgressRepository.existsByUserIdAndVocabularyItem_Id(userId, vocabularyItemId)) {
            return;
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        VocabularyItem item = vocabularyAccessService.requireAccessible(userId, vocabularyItemId);

        vocabularyProgressRepository.save(new VocabularyProgress(user, item));
        vocabularyReviewService.scheduleLearned(user, item);
        studyActivityService.record(userId, StudyActivityType.VOCABULARY_LEARNED, PersonalizationContentType.VOCABULARY, item.getId(), 1);
    }

    private List<VocabularyItem> vocabularyItemsForAccessType(AccessLabel accessType) {
        if (accessType == null) {
            return vocabularyItemRepository.findByPublishStatusOrderBySortOrderAscIdAsc(PublishStatus.PUBLISHED);
        }
        return vocabularyItemRepository.findByPublishStatusAndAccessLabelOrderBySortOrderAscIdAsc(PublishStatus.PUBLISHED, accessType);
    }

    private boolean matches(String expected, String actual) {
        return expected == null
                || expected.isBlank()
                || (actual != null && actual.toLowerCase(Locale.ROOT).equals(expected.toLowerCase(Locale.ROOT)));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.toLowerCase(Locale.ROOT);
    }

}
