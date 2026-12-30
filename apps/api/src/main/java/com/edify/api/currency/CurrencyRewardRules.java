package com.edify.api.currency;

import org.springframework.stereotype.Component;

import com.edify.api.ranking.RankingActivityType;

/**
 * Nón Lá (spendable currency) is intentionally decoupled from XP (ranking points).
 * XP accrues on every learning action to drive the leaderboard, while Nón Lá is a
 * scarcer reward granted mainly for completing meaningful activities, so it keeps
 * value as shop currency. Returning 0 means "no currency for this action" (XP only).
 */
@Component
public class CurrencyRewardRules {

    public int nonLaReward(RankingActivityType activityType) {
        return switch (activityType) {
            case COMPLETE_VOCABULARY_SESSION -> 5;
            case COMPLETE_VOCABULARY_QUIZ -> 10;
            case COMPLETE_GRAMMAR_LESSON -> 8;
            case SUBMIT_LISTENING, SUBMIT_READING, SUBMIT_QUIZ -> 10;
            case DAILY_STREAK_BONUS -> 3;
            // Per-card / per-correct-answer actions grant XP only, no currency.
            case ANSWER_VOCABULARY_CARD, ANSWER_VOCABULARY_QUIZ_CORRECT -> 0;
        };
    }
}
