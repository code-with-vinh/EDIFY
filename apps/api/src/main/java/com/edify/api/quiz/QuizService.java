package com.edify.api.quiz;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.ActivityType;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.Skill;
import com.edify.api.content.PublishedContentPolicy;
import com.edify.api.currency.RewardOutcome;
import com.edify.api.currency.RewardService;
import com.edify.api.practice.AttemptScoringService;
import com.edify.api.personalization.PersonalizationContentType;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.personalization.StudyActivityType;
import com.edify.api.progress.dto.AttemptSummaryResponse;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.question.dto.AttemptRequest;
import com.edify.api.question.dto.AttemptResponse;
import com.edify.api.quiz.dto.QuizResponse;
import com.edify.api.quiz.dto.QuizSummaryResponse;
import com.edify.api.ranking.RankingActivityType;
import com.edify.api.ranking.SourceType;
import com.edify.api.subscription.application.PremiumAccessService;

@Service
public class QuizService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final AttemptScoringService scoringService;
    private final QuizMapper mapper;
    private final PublishedContentPolicy publishedContentPolicy;
    private final PremiumAccessService premiumAccessService;
    private final StudyActivityService studyActivityService;
    private final RewardService rewardService;

    public QuizService(
            QuizRepository quizRepository,
            QuestionRepository questionRepository,
            QuizAttemptRepository quizAttemptRepository,
            AttemptScoringService scoringService,
            QuizMapper mapper,
            PublishedContentPolicy publishedContentPolicy,
            PremiumAccessService premiumAccessService,
            StudyActivityService studyActivityService,
            RewardService rewardService) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.scoringService = scoringService;
        this.mapper = mapper;
        this.publishedContentPolicy = publishedContentPolicy;
        this.premiumAccessService = premiumAccessService;
        this.studyActivityService = studyActivityService;
        this.rewardService = rewardService;
    }

    @Transactional(readOnly = true)
    public List<QuizSummaryResponse> list(Skill skill, String topic) {
        return list(null, skill, topic);
    }

    @Transactional(readOnly = true)
    public List<QuizSummaryResponse> list(UUID userId, Skill skill, String topic) {
        return quizRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(quiz -> publishedContentPolicy.isLearnerVisible(quiz.getPublishStatus()))
                .filter(quiz -> skill == null || quiz.getSkill() == skill)
                .filter(quiz -> matches(topic, quiz.getTopic()))
                .map(mapper::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public QuizResponse get(UUID userId, Long id) {
        Quiz quiz = findPublished(userId, id);
        var questions = questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(
                QuestionOwnerType.QUIZ,
                id);
        return mapper.toResponse(quiz, questions);
    }

    @Transactional
    public AttemptResponse submitAttempt(UUID userId, Long id, AttemptRequest request) {
        findPublished(userId, id);
        AttemptResponse response = scoringService.score(userId, ActivityType.QUIZ, id, QuestionOwnerType.QUIZ, request);
        studyActivityService.record(userId, StudyActivityType.QUIZ_ATTEMPTED, PersonalizationContentType.QUIZ, id, 1);
        RewardOutcome reward = rewardService.awardAndReport(userId, SourceType.QUIZ_ATTEMPT, id, RankingActivityType.SUBMIT_QUIZ, response.scorePercent(), null);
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

    @Transactional(readOnly = true)
    public List<AttemptSummaryResponse> recentAttempts(UUID userId) {
        return quizAttemptRepository.findTop5ByUserIdOrderBySubmittedAtDesc(userId).stream()
                .map(attempt -> new AttemptSummaryResponse(
                        String.valueOf(attempt.getId()),
                        attempt.getTotalQuestions(),
                        attempt.getCorrectAnswers(),
                        attempt.getScorePercent()))
                .toList();
    }

    private Quiz findPublished(UUID userId, Long id) {
        boolean premiumActive = premiumAccessService.hasActivePremium(userId);
        return quizRepository.findById(id)
                .filter(quiz -> publishedContentPolicy.isLearnerVisible(quiz.getPublishStatus(), quiz.getAccessLabel(), premiumActive))
                .orElseThrow(() -> new IllegalArgumentException("Published quiz was not found"));
    }

    private boolean matches(String expected, String actual) {
        return expected == null
                || expected.isBlank()
                || (actual != null && actual.toLowerCase(Locale.ROOT).equals(expected.toLowerCase(Locale.ROOT)));
    }
}
