package com.edify.api.achievement;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.achievement.dto.AchievementResponse;
import com.edify.api.achievement.dto.AchievementsSummaryResponse;
import com.edify.api.currency.CurrencyService;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.ranking.LevelService;
import com.edify.api.ranking.RankingService;
import com.edify.api.vocabulary.VocabularyQuizSessionRepository;
import com.edify.api.vocabulary.VocabularyQuizSessionStatus;
import com.edify.api.vocabulary.VocabularyReviewStateRepository;
import com.edify.api.vocabulary.VocabularyReviewStatus;

@Service
public class AchievementService {

    private final UserAchievementRepository userAchievementRepository;
    private final RankingService rankingService;
    private final LevelService levelService;
    private final StudyActivityService studyActivityService;
    private final VocabularyQuizSessionRepository quizSessionRepository;
    private final VocabularyReviewStateRepository reviewStateRepository;
    private final CurrencyService currencyService;

    public AchievementService(
            UserAchievementRepository userAchievementRepository,
            RankingService rankingService,
            LevelService levelService,
            StudyActivityService studyActivityService,
            VocabularyQuizSessionRepository quizSessionRepository,
            VocabularyReviewStateRepository reviewStateRepository,
            CurrencyService currencyService) {
        this.userAchievementRepository = userAchievementRepository;
        this.rankingService = rankingService;
        this.levelService = levelService;
        this.studyActivityService = studyActivityService;
        this.quizSessionRepository = quizSessionRepository;
        this.reviewStateRepository = reviewStateRepository;
        this.currencyService = currencyService;
    }

    /**
     * Evaluates all achievement criteria, unlocks any newly-met achievements (awarding
     * Nón Lá once per achievement), and returns the full catalog plus what was just
     * unlocked. Idempotent: re-running grants nothing extra.
     */
    @Transactional
    public AchievementsSummaryResponse evaluateAndSummarize(UUID userId) {
        Map<AchievementMetric, Integer> metrics = metricSnapshot(userId);
        Map<String, java.time.Instant> unlockedAt = userAchievementRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(UserAchievement::getAchievementCode, UserAchievement::getUnlockedAt, (a, b) -> a));

        List<AchievementResponse> all = new ArrayList<>();
        List<AchievementResponse> newlyUnlocked = new ArrayList<>();

        for (AchievementDefinition def : AchievementDefinition.ordered()) {
            int current = metrics.getOrDefault(def.metric(), 0);
            boolean alreadyUnlocked = unlockedAt.containsKey(def.code());
            boolean meetsCriteria = current >= def.threshold();
            java.time.Instant when = unlockedAt.get(def.code());

            if (!alreadyUnlocked && meetsCriteria) {
                when = unlock(userId, def);
                if (when != null) {
                    AchievementResponse unlockedResponse = toResponse(def, current, true, when);
                    all.add(unlockedResponse);
                    newlyUnlocked.add(unlockedResponse);
                    continue;
                }
            }

            all.add(toResponse(def, current, alreadyUnlocked, when));
        }

        int unlockedCount = (int) all.stream().filter(AchievementResponse::unlocked).count();
        return new AchievementsSummaryResponse(unlockedCount, all.size(), all, newlyUnlocked);
    }

    private java.time.Instant unlock(UUID userId, AchievementDefinition def) {
        if (userAchievementRepository.existsByUserIdAndAchievementCode(userId, def.code())) {
            return null;
        }
        UserAchievement saved;
        try {
            saved = userAchievementRepository.save(new UserAchievement(userId, def.code()));
        } catch (DataIntegrityViolationException duplicate) {
            return null;
        }
        if (def.nonLaReward() > 0) {
            currencyService.earn(
                    userId,
                    def.nonLaReward(),
                    "ACHIEVEMENT",
                    null,
                    "Achievement reward: " + def.title(),
                    "achievement:" + userId + ":" + def.code());
        }
        return saved.getUnlockedAt();
    }

    private Map<AchievementMetric, Integer> metricSnapshot(UUID userId) {
        int totalXp = rankingService.totalPoints(userId);
        Map<AchievementMetric, Integer> metrics = new EnumMap<>(AchievementMetric.class);
        metrics.put(AchievementMetric.TOTAL_XP, totalXp);
        metrics.put(AchievementMetric.LEVEL, levelService.forXp(totalXp).level());
        metrics.put(AchievementMetric.STREAK_DAYS, studyActivityService.currentStreak(userId));
        metrics.put(AchievementMetric.QUIZZES_COMPLETED,
                Math.toIntExact(quizSessionRepository.countByUserIdAndStatus(userId, VocabularyQuizSessionStatus.COMPLETED)));
        metrics.put(AchievementMetric.WORDS_MASTERED,
                Math.toIntExact(reviewStateRepository.countByUserIdAndStatus(userId, VocabularyReviewStatus.MASTERED)));
        return metrics;
    }

    private AchievementResponse toResponse(AchievementDefinition def, int current, boolean unlocked, java.time.Instant unlockedAt) {
        return new AchievementResponse(
                def.code(),
                def.title(),
                def.description(),
                def.icon(),
                def.metric().name(),
                def.threshold(),
                def.nonLaReward(),
                Math.min(current, def.threshold()),
                unlocked,
                unlocked ? unlockedAt : null);
    }
}
