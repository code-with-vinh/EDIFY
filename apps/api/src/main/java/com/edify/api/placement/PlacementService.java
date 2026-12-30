package com.edify.api.placement;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.exception.StateConflictException;
import com.edify.api.personalization.LearnerPreferenceRepository;
import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.dto.PlacementAnswerRequest;
import com.edify.api.placement.dto.PlacementAnswerResponse;
import com.edify.api.placement.dto.PlacementProgressResponse;
import com.edify.api.placement.dto.PlacementQuestionResponse;
import com.edify.api.placement.dto.PlacementResultResponse;
import com.edify.api.placement.dto.PlacementReviewItemResponse;
import com.edify.api.placement.dto.PlacementSessionResponse;
import com.edify.api.placement.dto.PlacementSkillResultResponse;
import com.edify.api.placement.dto.PlacementSummaryResponse;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class PlacementService {
    public static final String RULE_VERSION = "PLACEMENT_V1";
    private static final Duration RETAKE_WAIT = Duration.ofDays(7);

    private final PlacementSessionRepository sessionRepository;
    private final PlacementSkillStateRepository stateRepository;
    private final PlacementAnswerRepository answerRepository;
    private final PlacementQuestionService questionService;
    private final PlacementScoringService scoringService;
    private final UserRepository userRepository;
    private final LearnerPreferenceRepository preferenceRepository;

    public PlacementService(
            PlacementSessionRepository sessionRepository,
            PlacementSkillStateRepository stateRepository,
            PlacementAnswerRepository answerRepository,
            PlacementQuestionService questionService,
            PlacementScoringService scoringService,
            UserRepository userRepository,
            LearnerPreferenceRepository preferenceRepository) {
        this.sessionRepository = sessionRepository;
        this.stateRepository = stateRepository;
        this.answerRepository = answerRepository;
        this.questionService = questionService;
        this.scoringService = scoringService;
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
    }

    @Transactional
    public PlacementSessionResponse startOrResume(UUID userId, LearnerLevel selfEstimate) {
        PlacementSession existing = sessionRepository
                .findByUserIdAndStatus(userId, PlacementSessionStatus.IN_PROGRESS)
                .orElse(null);
        if (existing != null) return toSessionResponse(existing);

        PlacementSession completed = sessionRepository
                .findFirstByUserIdAndStatusOrderByFinishedAtDesc(userId, PlacementSessionStatus.COMPLETED)
                .orElse(null);
        if (completed != null) return toSessionResponse(completed);

        return createSession(userId, selfEstimate);
    }

    private PlacementSessionResponse createSession(UUID userId, LearnerLevel selfEstimate) {
        User user = userRepository.findById(userId).orElseThrow();
        LearnerLevel estimate = selfEstimate != null ? selfEstimate : preferenceRepository.findByUserId(userId)
                .map(preference -> preference.getLevel())
                .orElse(LearnerLevel.A2);
        PlacementSession session = sessionRepository.save(new PlacementSession(user, estimate, RULE_VERSION));
        for (PlacementSkill skill : PlacementSkill.values()) {
            stateRepository.save(new PlacementSkillState(session, skill, scoringService.initialLevel(skill, estimate)));
        }
        return toSessionResponse(session);
    }

    @Transactional(readOnly = true)
    public PlacementSessionResponse current(UUID userId) {
        PlacementSession session = sessionRepository.findByUserIdAndStatus(userId, PlacementSessionStatus.IN_PROGRESS)
                .orElseGet(() -> sessionRepository
                        .findFirstByUserIdAndStatusOrderByFinishedAtDesc(userId, PlacementSessionStatus.COMPLETED)
                        .orElseThrow());
        return toSessionResponse(session);
    }

    @Transactional
    public PlacementAnswerResponse answer(UUID userId, UUID sessionId, PlacementAnswerRequest request) {
        PlacementSession session = ownedSession(userId, sessionId);
        if (session.getStatus() != PlacementSessionStatus.IN_PROGRESS) {
            throw new StateConflictException("Placement session is already complete");
        }

        PlacementSkillState state = currentState(session);
        PlacementQuestion expected = questionService.next(session, state);
        if (!expected.getId().equals(request.questionId())) {
            throw new StateConflictException("Placement question is stale or not the current question");
        }
        if (answerRepository.existsBySessionIdAndQuestionId(sessionId, request.questionId())) {
            throw new StateConflictException("Placement answer was already submitted");
        }
        if (!expected.options().contains(request.selectedAnswer())) {
            throw new IllegalArgumentException("Selected answer is not a valid option");
        }

        boolean correct = expected.getAnswerText().equals(request.selectedAnswer());
        boolean fast = request.timeSpentMs() < minimumExpectedTimeMs(expected);
        answerRepository.save(new PlacementAnswer(
                session, expected, request.selectedAnswer(), correct, request.timeSpentMs(), fast));

        PlacementScoringService.LevelUpdate update = scoringService.updateLevel(
                state.getCurrentLevel(), state.getCorrectStreak(), state.getWrongStreak(), correct);
        state.record(correct, fast, expected.getCefrLevel(), update.level(), update.correctStreak(), update.wrongStreak());

        boolean skillCompleted = scoringService.shouldStop(
                state.getQuestionCount(), state.getFastAnswerCount(), state.scores());
        if (skillCompleted) finishSkill(session, state);
        stateRepository.save(state);

        PlacementSessionResponse response = toSessionResponse(session);
        String transcript = skillCompleted
                && expected.getSkill() == PlacementSkill.LISTENING
                && expected.getAudio() != null
                ? expected.getAudio().getTranscript()
                : null;
        return new PlacementAnswerResponse(correct, expected.getExplanation(), transcript, response);
    }

    @Transactional(readOnly = true)
    public PlacementResultResponse result(UUID userId, UUID sessionId) {
        PlacementSession session = ownedSession(userId, sessionId);
        if (session.getStatus() != PlacementSessionStatus.COMPLETED) {
            throw new StateConflictException("Placement result is not ready");
        }
        return toResult(session);
    }

    @Transactional
    public PlacementSessionResponse retake(UUID userId) {
        PlacementSession active = sessionRepository.findByUserIdAndStatus(userId, PlacementSessionStatus.IN_PROGRESS).orElse(null);
        if (active != null) return toSessionResponse(active);

        PlacementSession latest = sessionRepository
                .findFirstByUserIdAndStatusOrderByFinishedAtDesc(userId, PlacementSessionStatus.COMPLETED)
                .orElse(null);
        if (latest != null && Instant.now().isBefore(latest.getFinishedAt().plus(RETAKE_WAIT))) {
            throw new StateConflictException("Placement retake is available at " + latest.getFinishedAt().plus(RETAKE_WAIT));
        }
        return createSession(userId, latest == null ? null : latest.getOverallLevel());
    }

    @Transactional(readOnly = true)
    public List<PlacementResultResponse> history(UUID userId) {
        return sessionRepository.findByUserIdAndStatusOrderByFinishedAtDesc(userId, PlacementSessionStatus.COMPLETED)
                .stream().map(this::toResult).toList();
    }

    @Transactional(readOnly = true)
    public PlacementSummaryResponse activeSummary(UUID userId) {
        PlacementSession session = sessionRepository
                .findFirstByUserIdAndStatusOrderByFinishedAtDesc(userId, PlacementSessionStatus.COMPLETED)
                .orElse(null);
        if (session == null) return null;
        Instant nextRetakeAt = session.getFinishedAt().plus(RETAKE_WAIT);
        return new PlacementSummaryResponse(
                session.getOverallLevel(), skillLevels(session), session.getConfidence().doubleValue(),
                session.weakSkills(), session.getRecommendedPath(), session.getNextGameArea(),
                session.getFinishedAt(), !Instant.now().isBefore(nextRetakeAt), nextRetakeAt);
    }

    private void finishSkill(PlacementSession session, PlacementSkillState state) {
        LearnerLevel finalLevel = scoringService.skillLevel(state.scores());
        double confidence = scoringService.confidence(state.getQuestionCount(), state.getFastAnswerCount(), state.scores());
        state.finish(finalLevel, confidence);

        PlacementSkill next = state.getSkill().next();
        if (next != null) {
            session.moveTo(next);
            sessionRepository.save(session);
            return;
        }

        Map<PlacementSkill, LearnerLevel> levels = new EnumMap<>(PlacementSkill.class);
        double confidenceTotal = 0;
        for (PlacementSkillState skillState : stateRepository.findBySessionIdOrderByIdAsc(session.getId())) {
            if (skillState.getSkill() == state.getSkill()) {
                levels.put(skillState.getSkill(), finalLevel);
                confidenceTotal += confidence;
            } else {
                levels.put(skillState.getSkill(), skillState.getFinalLevel());
                confidenceTotal += skillState.getConfidence().doubleValue();
            }
        }
        LearnerLevel overall = scoringService.overallLevel(levels);
        List<PlacementSkill> weak = scoringService.weakSkills(levels, overall);
        session.complete(overall, confidenceTotal / PlacementSkill.values().length, weak,
                scoringService.recommendedPath(overall, weak), scoringService.gameArea(overall));
        sessionRepository.save(session);

        preferenceRepository.findByUserId(session.getUser().getId()).ifPresent(preference -> {
            preference.update(overall, preference.getFocusAreas(), preference.getDailyTargetType(),
                    preference.getDailyTargetValue(), preference.getTimezone());
            preferenceRepository.save(preference);
        });
    }

    private PlacementSession ownedSession(UUID userId, UUID sessionId) {
        PlacementSession session = sessionRepository.findById(sessionId).orElseThrow();
        if (!session.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Placement session belongs to another learner");
        }
        return session;
    }

    private PlacementSkillState currentState(PlacementSession session) {
        return stateRepository.findBySessionIdAndSkill(session.getId(), session.getCurrentSkill()).orElseThrow();
    }

    private long minimumExpectedTimeMs(PlacementQuestion question) {
        return switch (question.getSkill()) {
            case VOCABULARY -> 3_000;
            case GRAMMAR -> 5_000;
            case READING -> 12_000;
            case LISTENING -> (question.getAudio() == null
                    ? question.getEstimatedTimeSec()
                    : question.getAudio().getDurationSec() + 2L) * 1_000;
        };
    }

    private PlacementSessionResponse toSessionResponse(PlacementSession session) {
        if (session.getStatus() == PlacementSessionStatus.COMPLETED) {
            return new PlacementSessionResponse(session.getId(), session.getStatus(), null, progress(session), toResult(session));
        }
        PlacementSkillState state = currentState(session);
        return new PlacementSessionResponse(
                session.getId(), session.getStatus(), toQuestion(questionService.next(session, state)), progress(session), null);
    }

    private PlacementQuestionResponse toQuestion(PlacementQuestion question) {
        return new PlacementQuestionResponse(
                question.getId(), question.getSkill(), question.getCefrLevel(), question.getQuestionType(),
                question.getQuestionText(), question.getPassage() == null ? null : question.getPassage().getContent(),
                question.getAudio() == null ? null : question.getAudio().getAudioUrl(),
                question.getAudio() == null ? null : question.getAudio().getDurationSec(),
                question.options(), question.getEstimatedTimeSec());
    }

    private PlacementProgressResponse progress(PlacementSession session) {
        List<PlacementSkillState> states = stateRepository.findBySessionIdOrderByIdAsc(session.getId());
        List<PlacementSkill> completed = states.stream()
                .filter(PlacementSkillState::isCompleted).map(PlacementSkillState::getSkill).toList();
        int answered = states.stream().mapToInt(PlacementSkillState::getQuestionCount).sum();
        LearnerLevel estimate = session.getStatus() == PlacementSessionStatus.COMPLETED
                ? session.getOverallLevel()
                : states.stream().filter(state -> state.getSkill() == session.getCurrentSkill()).findFirst()
                        .map(PlacementSkillState::getCurrentLevel).orElse(LearnerLevel.A1);
        return new PlacementProgressResponse(
                session.getCurrentSkill(),
                completed,
                answered,
                PlacementScoringService.MAX_QUESTIONS_PER_SKILL * PlacementSkill.values().length,
                estimate);
    }

    private PlacementResultResponse toResult(PlacementSession session) {
        List<PlacementSkillResultResponse> skills = stateRepository.findBySessionIdOrderByIdAsc(session.getId()).stream()
                .map(state -> new PlacementSkillResultResponse(
                        state.getSkill(), state.getFinalLevel(), state.getConfidence().doubleValue(), state.getQuestionCount()))
                .toList();
        Instant nextRetakeAt = session.getFinishedAt().plus(RETAKE_WAIT);
        return new PlacementResultResponse(
                session.getOverallLevel(), skills, session.getConfidence().doubleValue(), session.weakSkills(),
                session.getRecommendedPath(), session.getNextGameArea(), session.getFinishedAt(),
                !Instant.now().isBefore(nextRetakeAt), nextRetakeAt, reviewItems(session));
    }

    private List<PlacementReviewItemResponse> reviewItems(PlacementSession session) {
        return answerRepository.findBySessionIdOrderByCreatedAtAsc(session.getId()).stream()
                .map(answer -> {
                    PlacementQuestion question = answer.getQuestion();
                    return new PlacementReviewItemResponse(
                            question.getId(),
                            question.getSkill(),
                            question.getCefrLevel(),
                            question.getQuestionType(),
                            question.getQuestionText(),
                            question.getPassage() == null ? null : question.getPassage().getContent(),
                            question.getAudio() == null ? null : question.getAudio().getAudioUrl(),
                            question.getAudio() == null ? null : question.getAudio().getDurationSec(),
                            question.getAudio() == null ? null : question.getAudio().getTranscript(),
                            question.options(),
                            answer.getSelectedAnswer(),
                            question.getAnswerText(),
                            answer.isCorrect(),
                            question.getExplanation(),
                            answer.getTimeSpentMs());
                })
                .toList();
    }

    private Map<PlacementSkill, LearnerLevel> skillLevels(PlacementSession session) {
        Map<PlacementSkill, LearnerLevel> levels = new EnumMap<>(PlacementSkill.class);
        stateRepository.findBySessionIdOrderByIdAsc(session.getId())
                .forEach(state -> levels.put(state.getSkill(), state.getFinalLevel()));
        return levels;
    }
}
