package com.edify.api.personalization;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.user.User;
import com.edify.api.user.UserRepository;
import com.edify.api.personalization.dto.LearningActivityResponse;
import com.edify.api.ranking.RankingPeriodService;

@Service
public class StudyActivityService {

    private final StudyActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final RankingPeriodService periodService;

    private static final Set<LearningActivityType> STUDY_STREAK_ACTIVITY_TYPES = EnumSet.of(
            LearningActivityType.VOCABULARY_VIEWED,
            LearningActivityType.VOCABULARY_SESSION_STARTED,
            LearningActivityType.VOCABULARY_SESSION_COMPLETED,
            LearningActivityType.VOCABULARY_LEARNED,
            LearningActivityType.VOCABULARY_REVIEWED,
            LearningActivityType.VOCABULARY_QUIZ_STARTED,
            LearningActivityType.VOCABULARY_QUIZ_SUBMITTED,
            LearningActivityType.VOCABULARY_QUIZ_RETRY_STARTED,
            LearningActivityType.GRAMMAR_LESSON_COMPLETED,
            LearningActivityType.LISTENING_SUBMITTED,
            LearningActivityType.READING_SUBMITTED,
            LearningActivityType.QUIZ_SUBMITTED);

    public StudyActivityService(
            StudyActivityRepository activityRepository,
            UserRepository userRepository,
            RankingPeriodService periodService) {
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
        this.periodService = periodService;
    }

    @Transactional
    public void record(UUID userId, StudyActivityType activityType, PersonalizationContentType contentType, Long contentId, int quantity) {
        record(userId, toLearningActivityType(activityType), toModule(contentType), contentType, contentId, null, null, null, null, quantity, null);
    }

    @Transactional
    public void record(
            UUID userId,
            LearningActivityType activityType,
            LearningModule module,
            PersonalizationContentType contentType,
            Long contentId,
            String targetTitle,
            String summary,
            BigDecimal score,
            String metadataJson) {
        record(userId, activityType, module, contentType, contentId, targetTitle, summary, score, metadataJson, null, null);
    }

    @Transactional
    public void record(
            UUID userId,
            LearningActivityType activityType,
            LearningModule module,
            PersonalizationContentType contentType,
            Long contentId,
            String targetTitle,
            String summary,
            BigDecimal score,
            String metadataJson,
            Integer quantity,
            Integer durationMinutes) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        activityRepository.save(new StudyActivity(
                user,
                activityType,
                module,
                contentType,
                contentId,
                targetTitle,
                summary,
                score,
                metadataJson,
                quantity,
                durationMinutes,
                periodService.today()));
    }

    @Transactional(readOnly = true)
    public List<LearningActivityResponse> recent(UUID userId) {
        return activityRepository.findTop20ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public Map<String, Object> targetProgress(UUID userId, LearnerPreference preference) {
        long activityCount = countStudyActivitiesOn(userId, periodService.today());
        Map<String, Object> progress = new HashMap<>();
        progress.put("completed", activityCount);
        progress.put("targetType", preference == null ? "MINUTES" : preference.getDailyTargetType().name());
        progress.put("targetValue", preference == null ? 15 : preference.getDailyTargetValue());
        return progress;
    }

    public int currentStreak(UUID userId) {
        int streak = 0;
        LocalDate cursor = periodService.today();
        while (countStudyActivitiesOn(userId, cursor) > 0 && streak < 365) {
            streak += 1;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private long countStudyActivitiesOn(UUID userId, LocalDate activityDate) {
        return activityRepository.countByUserIdAndActivityDateAndActivityTypeIn(
                userId,
                activityDate,
                STUDY_STREAK_ACTIVITY_TYPES);
    }

    public LearningActivityResponse toResponse(StudyActivity activity) {
        return new LearningActivityResponse(
                activity.getId(),
                activity.getActivityType(),
                activity.getModule(),
                activity.getContentId(),
                activity.getTargetTitle(),
                activity.getSummary(),
                activity.getScore(),
                activity.getMetadataJson(),
                activity.getCreatedAt());
    }

    private LearningActivityType toLearningActivityType(StudyActivityType activityType) {
        return switch (activityType) {
            case VOCABULARY_LEARNED -> LearningActivityType.VOCABULARY_LEARNED;
            case VOCABULARY_REVIEWED -> LearningActivityType.VOCABULARY_REVIEWED;
            case LESSON_COMPLETED -> LearningActivityType.GRAMMAR_LESSON_COMPLETED;
            case QUIZ_ATTEMPTED -> LearningActivityType.QUIZ_SUBMITTED;
            case READING_ATTEMPTED -> LearningActivityType.READING_SUBMITTED;
            case LISTENING_ATTEMPTED -> LearningActivityType.LISTENING_SUBMITTED;
        };
    }

    private LearningModule toModule(PersonalizationContentType contentType) {
        if (contentType == null) {
            return null;
        }
        return switch (contentType) {
            case VOCABULARY -> LearningModule.VOCABULARY;
            case GRAMMAR -> LearningModule.GRAMMAR;
            case LISTENING -> LearningModule.LISTENING;
            case READING -> LearningModule.READING;
            case QUIZ -> LearningModule.QUIZ;
        };
    }
}
