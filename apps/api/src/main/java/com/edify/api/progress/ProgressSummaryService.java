package com.edify.api.progress;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.edify.api.common.ActivityType;
import com.edify.api.common.AccessLabel;
import com.edify.api.common.ModuleType;
import com.edify.api.common.PublishStatus;
import com.edify.api.grammar.GrammarLessonRepository;
import com.edify.api.listening.ListeningLessonRepository;
import com.edify.api.personalization.BookmarkRepository;
import com.edify.api.personalization.LearningModule;
import com.edify.api.personalization.PersonalizationContentType;
import com.edify.api.personalization.StudyActivityRepository;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.personalization.dto.LearningActivityResponse;
import com.edify.api.progress.dto.ProgressResponse;
import com.edify.api.progress.dto.AttemptSummaryResponse;
import com.edify.api.progress.dto.ModuleProgressResponse;
import com.edify.api.progress.dto.RecentScoreResponse;
import com.edify.api.progress.dto.VocabularyProgressSummaryResponse;
import com.edify.api.quiz.QuizAttemptRepository;
import com.edify.api.quiz.QuizRepository;
import com.edify.api.reading.ReadingLessonRepository;
import com.edify.api.subscription.application.PremiumAccessService;
import com.edify.api.vocabulary.VocabularyProgressRepository;
import com.edify.api.vocabulary.VocabularyItemRepository;
import com.edify.api.vocabulary.VocabularyQuizSessionRepository;
import com.edify.api.vocabulary.VocabularyQuizSessionStatus;
import com.edify.api.vocabulary.VocabularyReviewState;
import com.edify.api.vocabulary.VocabularyReviewStateRepository;
import com.edify.api.vocabulary.VocabularyReviewStatus;

@Service
public class ProgressSummaryService {

    private final UserProgressRepository userProgressRepository;
    private final VocabularyProgressRepository vocabularyProgressRepository;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final GrammarLessonRepository grammarLessonRepository;
    private final ListeningLessonRepository listeningLessonRepository;
    private final ReadingLessonRepository readingLessonRepository;
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final VocabularyItemRepository vocabularyItemRepository;
    private final VocabularyQuizSessionRepository vocabularyQuizSessionRepository;
    private final VocabularyReviewStateRepository vocabularyReviewStateRepository;
    private final BookmarkRepository bookmarkRepository;
    private final PremiumAccessService premiumAccessService;
    private final StudyActivityRepository studyActivityRepository;
    private final StudyActivityService studyActivityService;

    public ProgressSummaryService(
            UserProgressRepository userProgressRepository,
            VocabularyProgressRepository vocabularyProgressRepository,
            LessonCompletionRepository lessonCompletionRepository,
            GrammarLessonRepository grammarLessonRepository,
            ListeningLessonRepository listeningLessonRepository,
            ReadingLessonRepository readingLessonRepository,
            QuizRepository quizRepository,
            QuizAttemptRepository quizAttemptRepository,
            VocabularyItemRepository vocabularyItemRepository,
            VocabularyQuizSessionRepository vocabularyQuizSessionRepository,
            VocabularyReviewStateRepository vocabularyReviewStateRepository,
            BookmarkRepository bookmarkRepository,
            PremiumAccessService premiumAccessService,
            StudyActivityRepository studyActivityRepository,
            StudyActivityService studyActivityService) {
        this.userProgressRepository = userProgressRepository;
        this.vocabularyProgressRepository = vocabularyProgressRepository;
        this.lessonCompletionRepository = lessonCompletionRepository;
        this.grammarLessonRepository = grammarLessonRepository;
        this.listeningLessonRepository = listeningLessonRepository;
        this.readingLessonRepository = readingLessonRepository;
        this.quizRepository = quizRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.vocabularyItemRepository = vocabularyItemRepository;
        this.vocabularyQuizSessionRepository = vocabularyQuizSessionRepository;
        this.vocabularyReviewStateRepository = vocabularyReviewStateRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.premiumAccessService = premiumAccessService;
        this.studyActivityRepository = studyActivityRepository;
        this.studyActivityService = studyActivityService;
    }

    public ProgressResponse getProgress(UUID userId) {
        List<UserProgress> rows = userProgressRepository.findByUserId(userId);
        Map<ModuleType, Integer> completedLessons = new EnumMap<>(ModuleType.class);
        Map<ModuleType, BigDecimal> completion = new EnumMap<>(ModuleType.class);

        for (ModuleType module : ModuleType.values()) {
            completedLessons.put(module, 0);
            completion.put(module, BigDecimal.ZERO);
        }

        int learnedVocabularyCount = Math.toIntExact(vocabularyProgressRepository.countByUserId(userId));
        Instant lastActivityAt = null;

        for (UserProgress row : rows) {
            ModuleType module = row.getModuleType();
            completedLessons.put(module, row.getCompletedLessonCount());
            completion.put(module, row.getModuleCompletionPercent());

            if (module == ModuleType.VOCABULARY) {
                learnedVocabularyCount = Math.max(learnedVocabularyCount, row.getLearnedVocabularyCount());
            }

            if (row.getLastActivityAt() != null
                    && (lastActivityAt == null || row.getLastActivityAt().isAfter(lastActivityAt))) {
                lastActivityAt = row.getLastActivityAt();
            }
        }

        VocabularyProgressSummaryResponse vocabularySummary = vocabularySummary(userId, learnedVocabularyCount);
        List<ModuleProgressResponse> moduleProgress = List.of(
                vocabularyProgress(userId, vocabularySummary, completedLessons, completion),
                lessonProgress(userId, completedLessons, completion, ModuleType.GRAMMAR, grammarAccessibleIds(userId)),
                lessonProgress(userId, completedLessons, completion, ModuleType.LISTENING, listeningAccessibleIds(userId)),
                lessonProgress(userId, completedLessons, completion, ModuleType.READING, readingAccessibleIds(userId)),
                quizProgress(userId, completedLessons, completion));

        Instant latestCompletion = lessonCompletionRepository.findLatestCompletedAt(userId);
        Instant latestAttempt = quizAttemptRepository.findLatestSubmittedAt(userId);
        lastActivityAt = latest(lastActivityAt, latestCompletion);
        lastActivityAt = latest(lastActivityAt, latestAttempt);

        List<AttemptSummaryResponse> recentScores = quizAttemptRepository.findTop5ByUserIdOrderBySubmittedAtDesc(userId)
                .stream()
                .map(attempt -> new AttemptSummaryResponse(
                        String.valueOf(attempt.getId()),
                        attempt.getTotalQuestions(),
                        attempt.getCorrectAnswers(),
                        attempt.getScorePercent()))
                .toList();

        List<RecentScoreResponse> recentScoreDetails = quizAttemptRepository.findTop5ByUserIdOrderBySubmittedAtDesc(userId)
                .stream()
                .map(attempt -> new RecentScoreResponse(
                        String.valueOf(attempt.getId()),
                        toModuleType(attempt.getActivityType()),
                        attempt.getActivityId(),
                        null,
                        attempt.getTotalQuestions(),
                        attempt.getCorrectAnswers(),
                        attempt.getScorePercent(),
                        attempt.getSubmittedAt()))
                .toList();

        List<RecentScoreResponse> recentVocabularyQuizAttempts = vocabularyQuizSessionRepository
                .findTop5ByUserIdAndStatusOrderByCompletedAtDesc(userId, VocabularyQuizSessionStatus.COMPLETED)
                .stream()
                .map(session -> new RecentScoreResponse(
                        String.valueOf(session.getId()),
                        ModuleType.VOCABULARY,
                        session.getId(),
                        "Vocabulary quiz practice",
                        session.getActualCount(),
                        session.getCorrectCount(),
                        session.getScorePercent(),
                        session.getCompletedAt()))
                .toList();

        List<LearningActivityResponse> lastActivities = studyActivityRepository.findTop10ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(studyActivityService::toResponse)
                .toList();
        Map<LearningModule, LearningActivityResponse> lastActivityByModule = lastActivities.stream()
                .filter(activity -> activity.module() != null)
                .collect(Collectors.toMap(
                        LearningActivityResponse::module,
                        Function.identity(),
                        (first, ignored) -> first,
                        () -> new EnumMap<>(LearningModule.class)));

        return new ProgressResponse(
                learnedVocabularyCount,
                completedLessons,
                recentScores,
                lastActivityAt,
                completion,
                vocabularySummary,
                moduleProgress,
                recentScoreDetails,
                recentVocabularyQuizAttempts,
                lastActivities,
                lastActivityByModule,
                Instant.now());
    }

    private ModuleProgressResponse lessonProgress(
            UUID userId,
            Map<ModuleType, Integer> completedLessons,
            Map<ModuleType, BigDecimal> completion,
            ModuleType moduleType,
            Set<Long> accessibleLessonIds) {
        int completedCount = (int) lessonCompletionRepository.findByUserIdAndModuleType(userId, moduleType).stream()
                .map(LessonCompletion::getLessonId)
                .filter(accessibleLessonIds::contains)
                .count();
        completedLessons.put(moduleType, completedCount);
        BigDecimal percentage = percentage(completedCount, accessibleLessonIds.size());
        completion.put(moduleType, percentage);
        return new ModuleProgressResponse(moduleType, completedCount, accessibleLessonIds.size(), percentage);
    }

    private ModuleProgressResponse vocabularyProgress(
            UUID userId,
            VocabularyProgressSummaryResponse vocabularySummary,
            Map<ModuleType, Integer> completedLessons,
            Map<ModuleType, BigDecimal> completion) {
        long accessibleVocabularyCount = premiumAccessService.hasActivePremium(userId)
                ? vocabularyItemRepository.countByPublishStatus(PublishStatus.PUBLISHED)
                : vocabularyItemRepository.countByPublishStatusAndAccessLabel(PublishStatus.PUBLISHED, AccessLabel.FREE);
        BigDecimal legacyPercentage = completion.getOrDefault(ModuleType.VOCABULARY, BigDecimal.ZERO);
        if (accessibleVocabularyCount == 0 && legacyPercentage.compareTo(BigDecimal.ZERO) > 0) {
            return new ModuleProgressResponse(
                    ModuleType.VOCABULARY,
                    completedLessons.getOrDefault(ModuleType.VOCABULARY, 0),
                    0,
                    legacyPercentage);
        }

        int vocabularyLearningCount = vocabularySummary.studiedWords() > 0
                ? vocabularySummary.studiedWords()
                : vocabularySummary.learnedWords();
        int studiedCount = Math.toIntExact(Math.min(vocabularyLearningCount, accessibleVocabularyCount));
        completedLessons.put(ModuleType.VOCABULARY, studiedCount);
        BigDecimal percentage = percentage(studiedCount, accessibleVocabularyCount);
        completion.put(ModuleType.VOCABULARY, percentage);
        return new ModuleProgressResponse(ModuleType.VOCABULARY, studiedCount, accessibleVocabularyCount, percentage);
    }

    private BigDecimal percentage(long completed, long total) {
        if (total <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(completed)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private ModuleProgressResponse quizProgress(
            UUID userId,
            Map<ModuleType, Integer> completedLessons,
            Map<ModuleType, BigDecimal> completion) {
        Set<Long> accessibleQuizIds = quizAccessibleIds(userId);
        long attemptedQuizCount = quizAttemptRepository.findDistinctActivityIdsByUserIdAndActivityType(userId, ActivityType.QUIZ)
                .stream()
                .filter(accessibleQuizIds::contains)
                .count();
        completedLessons.put(ModuleType.QUIZ, Math.toIntExact(attemptedQuizCount));
        BigDecimal percentage = percentage(attemptedQuizCount, accessibleQuizIds.size());
        completion.put(ModuleType.QUIZ, percentage);
        return new ModuleProgressResponse(ModuleType.QUIZ, Math.toIntExact(attemptedQuizCount), accessibleQuizIds.size(), percentage);
    }

    private VocabularyProgressSummaryResponse vocabularySummary(UUID userId, int learnedVocabularyCount) {
        List<VocabularyReviewState> states = vocabularyReviewStateRepository.findByUserId(userId);
        int mastered = (int) states.stream().filter(state -> state.getStatus() == VocabularyReviewStatus.MASTERED).count();
        int hard = (int) states.stream().filter(state -> state.getStatus() == VocabularyReviewStatus.HARD).count();
        int needsReview = (int) states.stream()
                .filter(state -> state.getStatus() == VocabularyReviewStatus.HARD || state.isReviewDue())
                .count();
        int easy = states.stream().mapToInt(VocabularyReviewState::getEasyCount).sum();
        int hardResponses = states.stream().mapToInt(VocabularyReviewState::getHardCount).sum();
        int known = states.stream().mapToInt(VocabularyReviewState::getKnownCount).sum() + easy;
        int unknown = states.stream().mapToInt(VocabularyReviewState::getUnknownCount).sum() + hardResponses;
        long reviewQueue = vocabularyReviewStateRepository.countByUserIdAndNextReviewAtLessThanEqual(userId, Instant.now());
        int bookmarked = (int) bookmarkRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(bookmark -> bookmark.getContentType() == PersonalizationContentType.VOCABULARY)
                .count();
        BigDecimal averageMastery = states.isEmpty()
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(states.stream().mapToInt(VocabularyReviewState::getMasteryScore).average().orElse(0))
                        .setScale(2, RoundingMode.HALF_UP);
        return new VocabularyProgressSummaryResponse(
                states.size(),
                learnedVocabularyCount,
                mastered,
                needsReview,
                hard,
                bookmarked,
                Math.toIntExact(reviewQueue),
                known,
                unknown,
                easy,
                averageMastery);
    }

    private Set<Long> grammarAccessibleIds(UUID userId) {
        return grammarLessonRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(lesson -> canAccess(userId, lesson.getAccessLabel()))
                .map(com.edify.api.grammar.GrammarLesson::getId)
                .collect(Collectors.toSet());
    }

    private Set<Long> listeningAccessibleIds(UUID userId) {
        return listeningLessonRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(lesson -> canAccess(userId, lesson.getAccessLabel()))
                .map(com.edify.api.listening.ListeningLesson::getId)
                .collect(Collectors.toSet());
    }

    private Set<Long> readingAccessibleIds(UUID userId) {
        return readingLessonRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(lesson -> canAccess(userId, lesson.getAccessLabel()))
                .map(com.edify.api.reading.ReadingLesson::getId)
                .collect(Collectors.toSet());
    }

    private Set<Long> quizAccessibleIds(UUID userId) {
        return quizRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(quiz -> canAccess(userId, quiz.getAccessLabel()))
                .map(com.edify.api.quiz.Quiz::getId)
                .collect(Collectors.toSet());
    }

    private boolean canAccess(UUID userId, AccessLabel accessLabel) {
        return premiumAccessService.canAccess(userId, accessLabel);
    }

    private ModuleType toModuleType(ActivityType activityType) {
        return switch (activityType) {
            case LISTENING -> ModuleType.LISTENING;
            case READING -> ModuleType.READING;
            case QUIZ -> ModuleType.QUIZ;
        };
    }

    private Instant latest(Instant left, Instant right) {
        if (right == null) {
            return left;
        }
        if (left == null || right.isAfter(left)) {
            return right;
        }
        return left;
    }
}
