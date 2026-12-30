package com.edify.api.progress;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import com.edify.api.avatar.AvatarEquipmentService;
import com.edify.api.common.ModuleType;
import com.edify.api.currency.CurrencyService;
import com.edify.api.currency.dto.CurrencyWalletResponse;
import com.edify.api.personalization.LearnerPreference;
import com.edify.api.personalization.LearnerPreferenceRepository;
import com.edify.api.progress.dto.DashboardResponse;
import com.edify.api.progress.dto.NextActivityResponse;
import com.edify.api.progress.dto.ProgressResponse;
import com.edify.api.personalization.RecommendationService;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.ranking.RankingSummaryService;
import com.edify.api.placement.PlacementService;

@Service
public class DashboardService {

    private static final List<ModuleType> MODULE_ORDER = List.of(
            ModuleType.VOCABULARY,
            ModuleType.GRAMMAR,
            ModuleType.LISTENING,
            ModuleType.READING,
            ModuleType.QUIZ);

    private final ProgressSummaryService progressSummaryService;
    private final RecommendationService recommendationService;
    private final LearnerPreferenceRepository preferenceRepository;
    private final StudyActivityService studyActivityService;
    private final RankingSummaryService rankingSummaryService;
    private final CurrencyService currencyService;
    private final AvatarEquipmentService avatarEquipmentService;
    private PlacementService placementService;

    public DashboardService(ProgressSummaryService progressSummaryService) {
        this(progressSummaryService, null, null, null, null, null, null);
    }

    @Autowired
    public DashboardService(
            ProgressSummaryService progressSummaryService,
            RecommendationService recommendationService,
            LearnerPreferenceRepository preferenceRepository,
            StudyActivityService studyActivityService,
            RankingSummaryService rankingSummaryService,
            CurrencyService currencyService,
            AvatarEquipmentService avatarEquipmentService) {
        this.progressSummaryService = progressSummaryService;
        this.recommendationService = recommendationService;
        this.preferenceRepository = preferenceRepository;
        this.studyActivityService = studyActivityService;
        this.rankingSummaryService = rankingSummaryService;
        this.currencyService = currencyService;
        this.avatarEquipmentService = avatarEquipmentService;
    }

    public DashboardResponse getDashboard(UUID userId) {
        ProgressResponse progress = progressSummaryService.getProgress(userId);
        LearnerPreference preference = preferenceRepository == null ? null : preferenceRepository.findByUserId(userId).orElse(null);
        CurrencyWalletResponse wallet = currencyService == null ? null : currencyService.wallet(userId);
        var avatar = avatarEquipmentService == null ? null : avatarEquipmentService.avatar(userId);
        return new DashboardResponse(
                "Welcome back",
                preference == null ? null : preference.getLevel().name(),
                preference == null ? null : preference.getGoal().name(),
                studyActivityService == null || preference == null ? java.util.Map.of() : studyActivityService.targetProgress(userId, preference),
                MODULE_ORDER,
                progress,
                nextActivity(progress),
                recommendationService == null ? null : recommendationService.recommendations(userId),
                progress.lastActivities(),
                progress.vocabulary(),
                rankingSummaryService == null ? null : rankingSummaryService.summary(userId),
                wallet,
                avatar == null ? List.of() : avatar.equipment(),
                placementService == null ? null : placementService.activeSummary(userId));
    }

    @Autowired(required = false)
    void setPlacementService(PlacementService placementService) {
        this.placementService = placementService;
    }

    private NextActivityResponse nextActivity(ProgressResponse progress) {
        if (progress.vocabulary().reviewQueueCount() >= 5 || progress.vocabulary().hardWords() >= 3) {
            return new NextActivityResponse(
                    ModuleType.VOCABULARY,
                    "Practice vocabulary quiz",
                    "/vocabulary/quiz-practice");
        }

        ModuleType module = Arrays.stream(ModuleType.values())
                .filter(candidate -> progress.moduleCompletion()
                        .getOrDefault(candidate, BigDecimal.ZERO)
                        .compareTo(BigDecimal.valueOf(100)) < 0)
                .findFirst()
                .orElse(ModuleType.VOCABULARY);

        return switch (module) {
            case VOCABULARY -> new NextActivityResponse(module, "Review today's vocabulary", "/vocabulary");
            case GRAMMAR -> new NextActivityResponse(module, "Continue grammar lessons", "/grammar");
            case LISTENING -> new NextActivityResponse(module, "Practice listening", "/listening");
            case READING -> new NextActivityResponse(module, "Read a short passage", "/reading");
            case QUIZ -> new NextActivityResponse(module, "Take a mixed quiz", "/quiz");
        };
    }
}
