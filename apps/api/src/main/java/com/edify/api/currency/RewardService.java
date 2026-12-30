package com.edify.api.currency;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.ranking.LearningPointEvent;
import com.edify.api.ranking.LearningPointService;
import com.edify.api.ranking.RankingActivityType;
import com.edify.api.ranking.SourceType;

@Service
public class RewardService {

    private final LearningPointService learningPointService;
    private final CurrencyService currencyService;
    private final CurrencyRewardRules currencyRewardRules;

    public RewardService(
            LearningPointService learningPointService,
            CurrencyService currencyService,
            CurrencyRewardRules currencyRewardRules) {
        this.learningPointService = learningPointService;
        this.currencyService = currencyService;
        this.currencyRewardRules = currencyRewardRules;
    }

    @Transactional
    public Optional<LearningPointEvent> award(
            UUID userId,
            SourceType sourceType,
            Long sourceId,
            RankingActivityType activityType,
            BigDecimal score,
            String metadataJson) {
        List<LearningPointEvent> events = learningPointService.awardEvents(userId, sourceType, sourceId, activityType, score, metadataJson);
        awardCurrencyForEvents(userId, events);
        return events.stream().findFirst();
    }

    /**
     * Same as {@link #award} but reports how much XP and Nón Lá were granted so the
     * caller can show post-activity feedback.
     */
    @Transactional
    public RewardOutcome awardAndReport(
            UUID userId,
            SourceType sourceType,
            Long sourceId,
            RankingActivityType activityType,
            BigDecimal score,
            String metadataJson) {
        List<LearningPointEvent> events = learningPointService.awardEvents(userId, sourceType, sourceId, activityType, score, metadataJson);
        int xp = events.stream().mapToInt(LearningPointEvent::getPoints).sum();
        int nonLa = awardCurrencyForEvents(userId, events);
        return new RewardOutcome(xp, nonLa);
    }

    private int awardCurrencyForEvents(UUID userId, List<LearningPointEvent> events) {
        int total = 0;
        for (LearningPointEvent saved : events) {
            int nonLaAmount = currencyRewardRules.nonLaReward(saved.getActivityType());
            if (nonLaAmount <= 0) {
                continue;
            }
            currencyService.earn(
                    userId,
                    nonLaAmount,
                    saved.getSourceType().name(),
                    saved.getSourceId(),
                    "Nón Lá reward: " + saved.getActivityType().name(),
                    saved.getDeduplicationKey());
            total += nonLaAmount;
        }
        return total;
    }
}
