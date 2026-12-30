package com.edify.api.vocabulary;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.PublishStatus;
import com.edify.api.personalization.BookmarkRepository;
import com.edify.api.personalization.PersonalizationContentType;
import com.edify.api.vocabulary.dto.VocabularyQuizAnswerOptionResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizAvailableCountResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizOptionsResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizSettingsRequest;

@Service
public class VocabularyQuizGenerationService {

    public static final List<Integer> WORD_COUNTS = List.of(5, 10, 15, 20, 30);
    private static final List<String> WORD_TYPES = List.of(
            "ALL",
            "noun",
            "verb",
            "adjective",
            "adverb",
            "phrase",
            "idiom",
            "phrasal verb",
            "other",
            "unknown");

    private final VocabularyItemRepository vocabularyItemRepository;
    private final VocabularyProgressRepository vocabularyProgressRepository;
    private final VocabularyReviewStateRepository reviewStateRepository;
    private final BookmarkRepository bookmarkRepository;
    private final VocabularyAccessService vocabularyAccessService;
    private final VocabularyQuizMapper mapper;

    public VocabularyQuizGenerationService(
            VocabularyItemRepository vocabularyItemRepository,
            VocabularyProgressRepository vocabularyProgressRepository,
            VocabularyReviewStateRepository reviewStateRepository,
            BookmarkRepository bookmarkRepository,
            VocabularyAccessService vocabularyAccessService,
            VocabularyQuizMapper mapper) {
        this.vocabularyItemRepository = vocabularyItemRepository;
        this.vocabularyProgressRepository = vocabularyProgressRepository;
        this.reviewStateRepository = reviewStateRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.vocabularyAccessService = vocabularyAccessService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public VocabularyQuizOptionsResponse options(UUID userId) {
        Set<com.edify.api.common.AccessLabel> labels = vocabularyAccessService.hasPremium(userId)
                ? Set.of(com.edify.api.common.AccessLabel.FREE, com.edify.api.common.AccessLabel.PREMIUM)
                : Set.of(com.edify.api.common.AccessLabel.FREE);
        List<String> levels = withAll(vocabularyItemRepository.findDistinctLevels(PublishStatus.PUBLISHED, labels));
        List<String> topics = withAll(vocabularyItemRepository.findDistinctTopics(PublishStatus.PUBLISHED, labels));
        return new VocabularyQuizOptionsResponse(
                List.of(VocabularyQuizDirection.values()),
                WORD_TYPES,
                levels,
                topics,
                List.of(VocabularyQuizWordSource.values()),
                WORD_COUNTS);
    }

    @Transactional(readOnly = true)
    public VocabularyQuizAvailableCountResponse availableCount(UUID userId, VocabularyQuizSettingsRequest request) {
        int requested = requestedCount(request);
        int available = generatedQuestions(userId, request, Optional.empty()).size();
        String message = available == 0
                ? "No safe vocabulary quiz questions are available for these settings"
                : available < requested ? "Only %d safe questions are available".formatted(available) : null;
        return new VocabularyQuizAvailableCountResponse(requested, available, available > 0, message);
    }

    @Transactional(readOnly = true)
    public List<GeneratedQuestion> generatedQuestions(UUID userId, VocabularyQuizSettingsRequest request, Optional<Collection<Long>> forcedVocabularyIds) {
        int requested = requestedCount(request);
        List<VocabularyItem> pool = eligiblePool(userId, request, forcedVocabularyIds);
        List<GeneratedQuestion> generated = new ArrayList<>();
        for (VocabularyItem item : pool) {
            VocabularyQuizQuestionType type = questionType(request.direction(), item, generated.size());
            Optional<GeneratedQuestion> question = generatedQuestion(userId, item, type);
            question.ifPresent(generated::add);
            if (generated.size() >= requested) {
                break;
            }
        }
        return generated;
    }

    public int requestedCount(VocabularyQuizSettingsRequest request) {
        Integer requested = request.requestedCount();
        if (requested == null || !WORD_COUNTS.contains(requested)) {
            throw new IllegalArgumentException("Unsupported vocabulary quiz word count");
        }
        return requested;
    }

    private Optional<GeneratedQuestion> generatedQuestion(UUID userId, VocabularyItem item, VocabularyQuizQuestionType type) {
        String questionText = prompt(item, type);
        String correctAnswer = answer(item, type);
        if (isBlank(questionText) || isBlank(correctAnswer)) {
            return Optional.empty();
        }
        List<VocabularyItem> distractorItems = distractorItems(userId, item, type);
        Map<String, String> uniqueValues = new LinkedHashMap<>();
        for (VocabularyItem distractor : distractorItems) {
            String value = answer(distractor, type);
            String key = normalize(value);
            if (!key.isBlank() && !key.equals(normalize(correctAnswer))) {
                uniqueValues.putIfAbsent(key, value);
            }
            if (uniqueValues.size() >= 3) {
                break;
            }
        }
        if (uniqueValues.size() < 3) {
            return Optional.empty();
        }
        List<String> answerTexts = new ArrayList<>();
        answerTexts.add(correctAnswer);
        answerTexts.addAll(uniqueValues.values().stream().limit(3).toList());
        Collections.shuffle(answerTexts, new Random(Objects.hash(item.getId(), type)));
        List<VocabularyQuizAnswerOptionResponse> options = new ArrayList<>();
        for (int i = 0; i < answerTexts.size(); i += 1) {
            options.add(new VocabularyQuizAnswerOptionResponse(String.valueOf((char) ('A' + i)), answerTexts.get(i)));
        }
        return Optional.of(new GeneratedQuestion(item, type, questionText, correctAnswer, mapper.optionsJson(options)));
    }

    private List<VocabularyItem> eligiblePool(UUID userId, VocabularyQuizSettingsRequest request, Optional<Collection<Long>> forcedVocabularyIds) {
        Set<Long> forcedIds = forcedVocabularyIds.map(HashSet::new).orElse(null);
        Map<Long, VocabularyProgress> progressByItem = vocabularyProgressRepository.findByUserId(userId).stream()
                .collect(java.util.stream.Collectors.toMap(VocabularyProgress::getVocabularyItemId, Function.identity()));
        Map<Long, VocabularyReviewState> reviewByItem = reviewStateRepository.findByUserId(userId).stream()
                .collect(java.util.stream.Collectors.toMap(state -> state.getVocabularyItem().getId(), Function.identity()));
        Set<Long> bookmarkedIds = bookmarkRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(bookmark -> bookmark.getContentType() == PersonalizationContentType.VOCABULARY)
                .map(com.edify.api.personalization.Bookmark::getContentId)
                .collect(java.util.stream.Collectors.toSet());

        return vocabularyItemRepository.findByPublishStatusOrderBySortOrderAscIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(item -> forcedIds == null || forcedIds.contains(item.getId()))
                .filter(item -> vocabularyAccessService.isAccessible(userId, item))
                .filter(item -> matchesWordType(request.wordType(), item.getPartOfSpeech()))
                .filter(item -> matches(request.level(), item.getLevel()))
                .filter(item -> matches(request.topic(), item.getTopic()))
                .filter(item -> matchesSource(request.wordSource(), item, progressByItem, reviewByItem, bookmarkedIds))
                .sorted(Comparator.comparing(VocabularyItem::getId))
                .toList();
    }

    private List<VocabularyItem> distractorItems(UUID userId, VocabularyItem correct, VocabularyQuizQuestionType type) {
        List<VocabularyItem> all = vocabularyItemRepository.findByPublishStatusOrderBySortOrderAscIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(item -> !item.getId().equals(correct.getId()))
                .filter(item -> vocabularyAccessService.isAccessible(userId, item))
                .filter(item -> !isBlank(answer(item, type)))
                .toList();
        Comparator<VocabularyItem> comparator = Comparator
                .comparingInt((VocabularyItem item) -> distractorRank(correct, item))
                .thenComparing(VocabularyItem::getId);
        return all.stream().sorted(comparator).toList();
    }

    private int distractorRank(VocabularyItem correct, VocabularyItem candidate) {
        boolean sameTopic = same(correct.getTopic(), candidate.getTopic());
        boolean sameLevel = same(correct.getLevel(), candidate.getLevel());
        if (sameTopic && sameLevel) {
            return 0;
        }
        if (sameTopic) {
            return 1;
        }
        if (sameLevel) {
            return 2;
        }
        return 3;
    }

    private boolean matchesSource(
            VocabularyQuizWordSource source,
            VocabularyItem item,
            Map<Long, VocabularyProgress> progressByItem,
            Map<Long, VocabularyReviewState> reviewByItem,
            Set<Long> bookmarkedIds) {
        VocabularyQuizWordSource normalizedSource = source == null ? VocabularyQuizWordSource.ALL_ACCESSIBLE_WORDS : source;
        VocabularyReviewState state = reviewByItem.get(item.getId());
        boolean hasProgress = progressByItem.containsKey(item.getId());
        boolean hasReview = state != null;
        return switch (normalizedSource) {
            case NEW_WORDS -> !hasProgress && !hasReview;
            case REVIEW_WORDS -> state != null && (state.isReviewDue()
                    || state.getStatus() == VocabularyReviewStatus.HARD
                    || state.getLastResponse() == FlashcardResponse.NOT_KNOWN
                    || state.getMasteryScore() < 50);
            case BOOKMARKED_WORDS -> bookmarkedIds.contains(item.getId());
            case LEARNED_WORDS -> hasProgress || (state != null && state.getMasteryScore() > 0);
            case ALL_ACCESSIBLE_WORDS -> true;
        };
    }

    private VocabularyQuizQuestionType questionType(VocabularyQuizDirection direction, VocabularyItem item, int index) {
        VocabularyQuizDirection normalizedDirection = direction == null ? VocabularyQuizDirection.MIXED : direction;
        return switch (normalizedDirection) {
            case WORD_TO_MEANING -> VocabularyQuizQuestionType.WORD_TO_MEANING;
            case MEANING_TO_WORD -> VocabularyQuizQuestionType.MEANING_TO_WORD;
            case MIXED -> Math.abs(Objects.hash(item.getId(), index)) % 2 == 0
                    ? VocabularyQuizQuestionType.WORD_TO_MEANING
                    : VocabularyQuizQuestionType.MEANING_TO_WORD;
        };
    }

    private String prompt(VocabularyItem item, VocabularyQuizQuestionType type) {
        return type == VocabularyQuizQuestionType.WORD_TO_MEANING ? item.getWord() : item.getMeaning();
    }

    private String answer(VocabularyItem item, VocabularyQuizQuestionType type) {
        return type == VocabularyQuizQuestionType.WORD_TO_MEANING ? item.getMeaning() : item.getWord();
    }

    private boolean matchesWordType(String expected, String actual) {
        String normalizedExpected = normalizeFilter(expected);
        if (normalizedExpected == null) {
            return true;
        }
        if ("unknown".equals(normalizedExpected)) {
            return isBlank(actual) || !WORD_TYPES.contains(normalize(actual));
        }
        return normalize(actual).equals(normalizedExpected);
    }

    private boolean matches(String expected, String actual) {
        String normalizedExpected = normalizeFilter(expected);
        return normalizedExpected == null || normalize(actual).equals(normalizedExpected);
    }

    private String normalizeFilter(String value) {
        if (isBlank(value) || "ALL".equalsIgnoreCase(value)) {
            return null;
        }
        return normalize(value);
    }

    private boolean same(String left, String right) {
        return !isBlank(left) && normalize(left).equals(normalize(right));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private List<String> withAll(List<String> values) {
        List<String> result = new ArrayList<>();
        result.add("ALL");
        result.addAll(values);
        return result;
    }

    public record GeneratedQuestion(
            VocabularyItem vocabularyItem,
            VocabularyQuizQuestionType questionType,
            String questionText,
            String correctAnswer,
            String optionsJson
    ) {
    }
}
