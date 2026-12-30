package com.edify.api.practice;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.ActivityType;
import com.edify.api.common.ModuleType;
import com.edify.api.common.PublishStatus;
import com.edify.api.content.PublishedContentPolicy;
import com.edify.api.currency.RewardOutcome;
import com.edify.api.currency.RewardService;
import com.edify.api.listening.ListeningLesson;
import com.edify.api.listening.ListeningLessonRepository;
import com.edify.api.personalization.PersonalizationContentType;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.personalization.StudyActivityType;
import com.edify.api.progress.LessonCompletion;
import com.edify.api.progress.LessonCompletionRepository;
import com.edify.api.question.QuestionMapper;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.question.dto.AttemptRequest;
import com.edify.api.question.dto.AttemptResponse;
import com.edify.api.ranking.RankingActivityType;
import com.edify.api.ranking.SourceType;
import com.edify.api.subscription.application.PremiumAccessService;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class ListeningLessonService {

    private final ListeningLessonRepository lessonRepository;
    private final LessonCompletionRepository completionRepository;
    private final QuestionRepository questionRepository;
    private final QuestionMapper questionMapper;
    private final AttemptScoringService scoringService;
    private final UserRepository userRepository;
    private final PublishedContentPolicy publishedContentPolicy;
    private final PremiumAccessService premiumAccessService;
    private final StudyActivityService studyActivityService;
    private final RewardService rewardService;

    public ListeningLessonService(
            ListeningLessonRepository lessonRepository,
            LessonCompletionRepository completionRepository,
            QuestionRepository questionRepository,
            QuestionMapper questionMapper,
            AttemptScoringService scoringService,
            UserRepository userRepository,
            PublishedContentPolicy publishedContentPolicy,
            PremiumAccessService premiumAccessService,
            StudyActivityService studyActivityService,
            RewardService rewardService) {
        this.lessonRepository = lessonRepository;
        this.completionRepository = completionRepository;
        this.questionRepository = questionRepository;
        this.questionMapper = questionMapper;
        this.scoringService = scoringService;
        this.userRepository = userRepository;
        this.publishedContentPolicy = publishedContentPolicy;
        this.premiumAccessService = premiumAccessService;
        this.studyActivityService = studyActivityService;
        this.rewardService = rewardService;
    }

    @Transactional(readOnly = true)
    public List<PracticeLessonSummaryResponse> list(UUID userId, String level, String topic) {
        Set<Long> completedIds = completionRepository.findByUserIdAndModuleType(userId, ModuleType.LISTENING)
                .stream()
                .map(LessonCompletion::getLessonId)
                .collect(Collectors.toSet());
        return lessonRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(lesson -> publishedContentPolicy.isLearnerVisible(lesson.getPublishStatus()))
                .filter(lesson -> matches(level, lesson.getLevel()))
                .filter(lesson -> matches(topic, lesson.getTopic()))
                .map(lesson -> new PracticeLessonSummaryResponse(
                        lesson.getId(),
                        lesson.getTitle(),
                        lesson.getLevel(),
                        lesson.getTopic(),
                        completedIds.contains(lesson.getId()),
                        lesson.getAccessLabel(),
                        lesson.getPublishStatus()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ListeningLessonResponse get(UUID userId, Long id) {
        ListeningLesson lesson = findPublished(userId, id);
        boolean completed = completionRepository.existsByUserIdAndModuleTypeAndLessonId(
                userId,
                ModuleType.LISTENING,
                id);
        var questions = questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(
                QuestionOwnerType.LISTENING_LESSON,
                id);
        return new ListeningLessonResponse(
                lesson.getId(),
                lesson.getTitle(),
                lesson.getLevel(),
                lesson.getTopic(),
                completed,
                lesson.getAccessLabel(),
                lesson.getPublishStatus(),
                lesson.getAudioUrl(),
                lesson.getTranscript(),
                questions.stream().map(questionMapper::toResponse).toList());
    }

    @Transactional
    public AttemptResponse submitAttempt(UUID userId, Long id, AttemptRequest request) {
        findPublished(userId, id);
        AttemptResponse response = scoringService.score(
                userId,
                ActivityType.LISTENING,
                id,
                QuestionOwnerType.LISTENING_LESSON,
                request);
        completeIfNeeded(userId, id);
        studyActivityService.record(userId, StudyActivityType.LISTENING_ATTEMPTED, PersonalizationContentType.LISTENING, id, 1);
        RewardOutcome reward = rewardService.awardAndReport(userId, SourceType.LISTENING_PRACTICE, id, RankingActivityType.SUBMIT_LISTENING, response.scorePercent(), null);
        return new AttemptResponse(
                response.attemptId(),
                response.totalQuestions(),
                response.correctAnswers(),
                response.scorePercent(),
                response.feedback(),
                reward.xpEarned(),
                reward.nonLaEarned()
        );
    }

    private ListeningLesson findPublished(UUID userId, Long id) {
        boolean premiumActive = premiumAccessService.hasActivePremium(userId);
        return lessonRepository.findById(id)
                .filter(lesson -> publishedContentPolicy.isLearnerVisible(lesson.getPublishStatus(), lesson.getAccessLabel(), premiumActive))
                .orElseThrow(() -> new IllegalArgumentException("Published listening lesson was not found"));
    }

    private void completeIfNeeded(UUID userId, Long id) {
        if (completionRepository.existsByUserIdAndModuleTypeAndLessonId(userId, ModuleType.LISTENING, id)) {
            return;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        completionRepository.save(new LessonCompletion(user, ModuleType.LISTENING, id));
    }

    private boolean matches(String expected, String actual) {
        return expected == null
                || expected.isBlank()
                || (actual != null && actual.toLowerCase(Locale.ROOT).equals(expected.toLowerCase(Locale.ROOT)));
    }
}
