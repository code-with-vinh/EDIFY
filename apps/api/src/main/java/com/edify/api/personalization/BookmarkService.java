package com.edify.api.personalization;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.AccessLabel;
import com.edify.api.exception.DuplicateResourceException;
import com.edify.api.exception.PremiumBookmarkRequiredException;
import com.edify.api.grammar.GrammarLessonRepository;
import com.edify.api.listening.ListeningLessonRepository;
import com.edify.api.personalization.dto.BookmarkInput;
import com.edify.api.personalization.dto.BookmarkResponse;
import com.edify.api.personalization.dto.BookmarkToggleResponse;
import com.edify.api.quiz.QuizRepository;
import com.edify.api.reading.ReadingLessonRepository;
import com.edify.api.subscription.application.PremiumAccessService;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.VocabularyAccessService;
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;

@Service
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final UserRepository userRepository;
    private final VocabularyItemRepository vocabularyRepository;
    private final GrammarLessonRepository grammarRepository;
    private final ListeningLessonRepository listeningRepository;
    private final ReadingLessonRepository readingRepository;
    private final QuizRepository quizRepository;
    private final PremiumAccessService premiumAccessService;
    private final VocabularyAccessService vocabularyAccessService;
    private final StudyActivityService studyActivityService;

    public BookmarkService(
            BookmarkRepository bookmarkRepository,
            UserRepository userRepository,
            VocabularyItemRepository vocabularyRepository,
            GrammarLessonRepository grammarRepository,
            ListeningLessonRepository listeningRepository,
            ReadingLessonRepository readingRepository,
            QuizRepository quizRepository,
            PremiumAccessService premiumAccessService,
            VocabularyAccessService vocabularyAccessService,
            StudyActivityService studyActivityService) {
        this.bookmarkRepository = bookmarkRepository;
        this.userRepository = userRepository;
        this.vocabularyRepository = vocabularyRepository;
        this.grammarRepository = grammarRepository;
        this.listeningRepository = listeningRepository;
        this.readingRepository = readingRepository;
        this.quizRepository = quizRepository;
        this.premiumAccessService = premiumAccessService;
        this.vocabularyAccessService = vocabularyAccessService;
        this.studyActivityService = studyActivityService;
    }

    @Transactional(readOnly = true)
    public List<BookmarkResponse> list(UUID userId) {
        return bookmarkRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public BookmarkResponse create(UUID userId, BookmarkInput input) {
        if (bookmarkRepository.existsByUserIdAndContentTypeAndContentId(userId, input.contentType(), input.contentId())) {
            throw new DuplicateResourceException("Bookmark already exists");
        }
        ContentReference reference = resolve(input.contentType(), input.contentId());
        if (!premiumAccessService.canAccess(userId, reference.accessLabel())) {
            throw new IllegalArgumentException("Premium content requires an active subscription");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        return toResponse(bookmarkRepository.save(new Bookmark(user, input.contentType(), input.contentId())));
    }

    @Transactional
    public void delete(UUID userId, Long id) {
        Bookmark bookmark = bookmarkRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new IllegalArgumentException("Bookmark was not found"));
        bookmarkRepository.delete(bookmark);
    }

    @Transactional
    public BookmarkToggleResponse toggleVocabulary(UUID userId, Long vocabularyId) {
        VocabularyItem vocabularyItem = vocabularyAccessService.requirePublished(vocabularyId);
        if (vocabularyItem.getAccessLabel() == AccessLabel.PREMIUM && !vocabularyAccessService.hasPremium(userId)) {
            throw new PremiumBookmarkRequiredException("This is a Premium vocabulary item. Upgrade to Premium to bookmark and review it later.");
        }
        return bookmarkRepository.findByUserIdAndContentTypeAndContentId(userId, PersonalizationContentType.VOCABULARY, vocabularyId)
                .map(bookmark -> {
                    bookmarkRepository.delete(bookmark);
                    studyActivityService.record(
                            userId,
                            LearningActivityType.VOCABULARY_UNBOOKMARKED,
                            LearningModule.VOCABULARY,
                            PersonalizationContentType.VOCABULARY,
                            vocabularyId,
                            vocabularyItem.getWord(),
                            "Removed bookmark: " + vocabularyItem.getWord(),
                            null,
                            null);
                    return new BookmarkToggleResponse(PersonalizationContentType.VOCABULARY, vocabularyId, false);
                })
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
                    bookmarkRepository.save(new Bookmark(user, PersonalizationContentType.VOCABULARY, vocabularyId));
                    studyActivityService.record(
                            userId,
                            LearningActivityType.VOCABULARY_BOOKMARKED,
                            LearningModule.VOCABULARY,
                            PersonalizationContentType.VOCABULARY,
                            vocabularyId,
                            vocabularyItem.getWord(),
                            "Bookmarked vocabulary: " + vocabularyItem.getWord(),
                            null,
                            null);
                    return new BookmarkToggleResponse(PersonalizationContentType.VOCABULARY, vocabularyId, true);
                });
    }

    private BookmarkResponse toResponse(Bookmark bookmark) {
        ContentReference reference = resolve(bookmark.getContentType(), bookmark.getContentId());
        return new BookmarkResponse(
                bookmark.getId(),
                bookmark.getContentType(),
                bookmark.getContentId(),
                reference.title(),
                reference.accessLabel(),
                bookmark.getCreatedAt());
    }

    private ContentReference resolve(PersonalizationContentType type, Long id) {
        return switch (type) {
            case VOCABULARY -> vocabularyRepository.findById(id)
                    .map(item -> new ContentReference(item.getWord(), item.getAccessLabel()))
                    .orElseThrow(() -> new IllegalArgumentException("Vocabulary item was not found"));
            case GRAMMAR -> grammarRepository.findById(id)
                    .map(item -> new ContentReference(item.getTitle(), item.getAccessLabel()))
                    .orElseThrow(() -> new IllegalArgumentException("Grammar lesson was not found"));
            case LISTENING -> listeningRepository.findById(id)
                    .map(item -> new ContentReference(item.getTitle(), item.getAccessLabel()))
                    .orElseThrow(() -> new IllegalArgumentException("Listening lesson was not found"));
            case READING -> readingRepository.findById(id)
                    .map(item -> new ContentReference(item.getTitle(), item.getAccessLabel()))
                    .orElseThrow(() -> new IllegalArgumentException("Reading lesson was not found"));
            case QUIZ -> quizRepository.findById(id)
                    .map(item -> new ContentReference(item.getTitle(), item.getAccessLabel()))
                    .orElseThrow(() -> new IllegalArgumentException("Quiz was not found"));
        };
    }

    private record ContentReference(String title, AccessLabel accessLabel) {
    }
}
