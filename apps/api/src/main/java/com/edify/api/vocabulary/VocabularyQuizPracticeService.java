package com.edify.api.vocabulary;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.currency.RewardOutcome;
import com.edify.api.currency.RewardService;
import com.edify.api.exception.StateConflictException;
import com.edify.api.personalization.LearningActivityType;
import com.edify.api.personalization.LearningModule;
import com.edify.api.personalization.PersonalizationContentType;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.ranking.RankingActivityType;
import com.edify.api.ranking.SourceType;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.VocabularyQuizGenerationService.GeneratedQuestion;
import com.edify.api.vocabulary.dto.RetryWrongWordsRequest;
import com.edify.api.vocabulary.dto.SaveVocabularyQuizAnswerRequest;
import com.edify.api.vocabulary.dto.VocabularyQuizAvailableCountResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizOptionsResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizResultResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizSessionResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizSettingsRequest;

@Service
public class VocabularyQuizPracticeService {

    private final VocabularyQuizGenerationService generationService;
    private final VocabularyQuizSessionRepository sessionRepository;
    private final VocabularyQuizQuestionRepository questionRepository;
    private final VocabularyQuizMapper mapper;
    private final UserRepository userRepository;
    private final VocabularyReviewStateService reviewStateService;
    private final VocabularyProgressRepository vocabularyProgressRepository;
    private final StudyActivityService studyActivityService;
    private final RewardService rewardService;

    public VocabularyQuizPracticeService(
            VocabularyQuizGenerationService generationService,
            VocabularyQuizSessionRepository sessionRepository,
            VocabularyQuizQuestionRepository questionRepository,
            VocabularyQuizMapper mapper,
            UserRepository userRepository,
            VocabularyReviewStateService reviewStateService,
            VocabularyProgressRepository vocabularyProgressRepository,
            StudyActivityService studyActivityService,
            RewardService rewardService) {
        this.generationService = generationService;
        this.sessionRepository = sessionRepository;
        this.questionRepository = questionRepository;
        this.mapper = mapper;
        this.userRepository = userRepository;
        this.reviewStateService = reviewStateService;
        this.vocabularyProgressRepository = vocabularyProgressRepository;
        this.studyActivityService = studyActivityService;
        this.rewardService = rewardService;
    }

    @Transactional(readOnly = true)
    public VocabularyQuizOptionsResponse options(UUID userId) {
        return generationService.options(userId);
    }

    @Transactional(readOnly = true)
    public VocabularyQuizAvailableCountResponse availableCount(UUID userId, VocabularyQuizSettingsRequest request) {
        return generationService.availableCount(userId, request);
    }

    @Transactional
    public VocabularyQuizSessionResponse create(UUID userId, VocabularyQuizSettingsRequest request) {
        return createFromGenerated(userId, request, null, java.util.Optional.empty(), LearningActivityType.VOCABULARY_QUIZ_STARTED);
    }

    @Transactional(readOnly = true)
    public VocabularyQuizSessionResponse get(UUID userId, Long sessionId) {
        return mapper.toSessionResponse(requireSession(userId, sessionId));
    }

    @Transactional
    public VocabularyQuizSessionResponse answer(UUID userId, Long sessionId, Long questionId, SaveVocabularyQuizAnswerRequest request) {
        VocabularyQuizSession session = requireSession(userId, sessionId);
        requireInProgress(session);
        VocabularyQuizQuestion question = questionRepository.findByIdAndSessionId(questionId, sessionId)
                .filter(candidate -> candidate.getSession().getUser().getId().equals(userId))
                .orElseThrow(() -> new IllegalArgumentException("Vocabulary quiz question was not found"));
        boolean optionExists = mapper.options(question.getOptionsJson()).stream()
                .anyMatch(option -> option.id().equals(request.selectedOptionId()));
        if (!optionExists) {
            throw new IllegalArgumentException("Selected answer option is not valid for this question");
        }
        question.saveAnswer(request.selectedOptionId());
        return mapper.toSessionResponse(session);
    }

    @Transactional
    public VocabularyQuizResultResponse submit(UUID userId, Long sessionId) {
        VocabularyQuizSession session = requireSession(userId, sessionId);
        requireInProgress(session);
        int correct = 0;
        int wrong = 0;
        RewardOutcome totalReward = RewardOutcome.NONE;
        for (VocabularyQuizQuestion question : session.getQuestions()) {
            String selectedText = mapper.options(question.getOptionsJson()).stream()
                    .filter(option -> option.id().equals(question.getSelectedAnswer()))
                    .map(com.edify.api.vocabulary.dto.VocabularyQuizAnswerOptionResponse::text)
                    .findFirst()
                    .orElse(null);
            boolean isCorrect = selectedText != null && selectedText.equals(question.getCorrectAnswer());
            question.grade(isCorrect);
            reviewStateService.recordQuizResult(userId, question.getVocabularyItem(), isCorrect);
            if (isCorrect) {
                correct += 1;
                markLearned(userId, session.getUser(), question.getVocabularyItem());
                totalReward = totalReward.plus(rewardService.awardAndReport(
                        userId,
                        SourceType.VOCABULARY_QUIZ_ANSWER,
                        question.getVocabularyItem().getId(),
                        RankingActivityType.ANSWER_VOCABULARY_QUIZ_CORRECT,
                        null,
                        "{\"sessionId\":" + sessionId + ",\"questionId\":" + question.getId() + "}"));
            } else {
                wrong += 1;
            }
        }
        BigDecimal score = session.getQuestions().isEmpty()
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(correct)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(session.getQuestions().size()), 2, RoundingMode.HALF_UP);
        session.complete(score, correct, wrong);
        studyActivityService.record(
                userId,
                LearningActivityType.VOCABULARY_QUIZ_SUBMITTED,
                LearningModule.VOCABULARY,
                PersonalizationContentType.VOCABULARY,
                session.getId(),
                "Vocabulary quiz",
                "Completed vocabulary quiz practice",
                score,
                "{\"correctCount\":" + correct + ",\"wrongCount\":" + wrong + "}");
        totalReward = totalReward.plus(rewardService.awardAndReport(
                userId,
                SourceType.VOCABULARY_QUIZ_SESSION,
                session.getId(),
                RankingActivityType.COMPLETE_VOCABULARY_QUIZ,
                score,
                "{\"correctCount\":" + correct + ",\"wrongCount\":" + wrong + "}"));
        return mapper.toResultResponse(session, totalReward.xpEarned(), totalReward.nonLaEarned());
    }

    @Transactional(readOnly = true)
    public VocabularyQuizResultResponse result(UUID userId, Long sessionId) {
        VocabularyQuizSession session = requireSession(userId, sessionId);
        if (session.getStatus() != VocabularyQuizSessionStatus.COMPLETED) {
            throw new StateConflictException("Vocabulary quiz session has not been submitted");
        }
        return mapper.toResultResponse(session);
    }

    @Transactional
    public VocabularyQuizSessionResponse retryWrong(UUID userId, Long sessionId, RetryWrongWordsRequest request) {
        VocabularyQuizSession original = requireSession(userId, sessionId);
        if (original.getStatus() != VocabularyQuizSessionStatus.COMPLETED) {
            throw new StateConflictException("Only completed vocabulary quiz sessions can be retried");
        }
        boolean includeAllWords = request != null && Boolean.TRUE.equals(request.includeAllWords());
        List<Long> vocabularyIds = original.getQuestions().stream()
                .filter(question -> includeAllWords || Boolean.FALSE.equals(question.isCorrect()))
                .map(question -> question.getVocabularyItem().getId())
                .toList();
        if (vocabularyIds.isEmpty()) {
            throw new StateConflictException("There are no wrong words to retry");
        }
        VocabularyQuizDirection direction = request == null || request.direction() == null
                ? original.getDirection()
                : request.direction();
        if (direction == VocabularyQuizDirection.WORD_TO_MEANING && original.getDirection() == VocabularyQuizDirection.MEANING_TO_WORD) {
            direction = VocabularyQuizDirection.MEANING_TO_WORD;
        }
        VocabularyQuizSettingsRequest retrySettings = new VocabularyQuizSettingsRequest(
                direction == VocabularyQuizDirection.MEANING_TO_WORD ? VocabularyQuizDirection.MEANING_TO_WORD : direction == VocabularyQuizDirection.WORD_TO_MEANING ? VocabularyQuizDirection.WORD_TO_MEANING : VocabularyQuizDirection.MIXED,
                original.getWordType(),
                original.getLevel(),
                original.getTopic(),
                VocabularyQuizWordSource.ALL_ACCESSIBLE_WORDS,
                nearestRequestedCount(Math.max(1, Math.min(30, vocabularyIds.size()))));
        return createFromGenerated(userId, retrySettings, original, java.util.Optional.of(vocabularyIds), LearningActivityType.VOCABULARY_QUIZ_RETRY_STARTED);
    }

    private VocabularyQuizSessionResponse createFromGenerated(
            UUID userId,
            VocabularyQuizSettingsRequest request,
            VocabularyQuizSession original,
            java.util.Optional<Collection<Long>> forcedIds,
            LearningActivityType activityType) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        List<GeneratedQuestion> generated = generationService.generatedQuestions(userId, request, forcedIds);
        if (generated.isEmpty()) {
            throw new IllegalArgumentException("No safe vocabulary quiz questions are available for these settings");
        }
        VocabularyQuizSession session = new VocabularyQuizSession(
                user,
                request.direction(),
                normalizeFilter(request.wordType()),
                normalizeFilter(request.level()),
                normalizeFilter(request.topic()),
                request.wordSource(),
                generationService.requestedCount(request),
                generated.size(),
                original);
        for (int i = 0; i < generated.size(); i += 1) {
            GeneratedQuestion generatedQuestion = generated.get(i);
            session.addQuestion(new VocabularyQuizQuestion(
                    generatedQuestion.vocabularyItem(),
                    generatedQuestion.questionType(),
                    generatedQuestion.questionText(),
                    generatedQuestion.correctAnswer(),
                    generatedQuestion.optionsJson(),
                    i + 1));
        }
        VocabularyQuizSession saved = sessionRepository.save(session);
        studyActivityService.record(
                userId,
                activityType,
                LearningModule.VOCABULARY,
                PersonalizationContentType.VOCABULARY,
                saved.getId(),
                "Vocabulary quiz",
                activityType == LearningActivityType.VOCABULARY_QUIZ_RETRY_STARTED
                        ? "Started retry vocabulary quiz"
                        : "Started vocabulary quiz practice",
                null,
                "{\"actualCount\":" + saved.getActualCount() + "}");
        return mapper.toSessionResponse(saved);
    }

    private VocabularyQuizSession requireSession(UUID userId, Long sessionId) {
        return sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Vocabulary quiz session was not found"));
    }

    private void requireInProgress(VocabularyQuizSession session) {
        if (session.getStatus() != VocabularyQuizSessionStatus.IN_PROGRESS) {
            throw new StateConflictException("Vocabulary quiz session is not in progress");
        }
    }

    private void markLearned(UUID userId, User user, VocabularyItem item) {
        if (!vocabularyProgressRepository.existsByUserIdAndVocabularyItem_Id(userId, item.getId())) {
            vocabularyProgressRepository.save(new VocabularyProgress(user, item));
        }
    }

    private int nearestRequestedCount(int count) {
        for (Integer option : VocabularyQuizGenerationService.WORD_COUNTS) {
            if (count <= option) {
                return option;
            }
        }
        return 30;
    }

    private String normalizeFilter(String value) {
        return value == null || value.isBlank() || "ALL".equalsIgnoreCase(value) ? null : value;
    }
}
