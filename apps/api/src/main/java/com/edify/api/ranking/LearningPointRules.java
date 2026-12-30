package com.edify.api.ranking;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

@Component
public class LearningPointRules {

    public int basePoints(RankingActivityType activityType) {
        return switch (activityType) {
            case COMPLETE_VOCABULARY_SESSION -> 10;
            case ANSWER_VOCABULARY_CARD -> 1;
            case COMPLETE_VOCABULARY_QUIZ -> 20;
            case ANSWER_VOCABULARY_QUIZ_CORRECT -> 1;
            case COMPLETE_GRAMMAR_LESSON -> 15;
            case SUBMIT_LISTENING, SUBMIT_READING, SUBMIT_QUIZ -> 20;
            case DAILY_STREAK_BONUS -> 5;
        };
    }

    public int scoreBonus(BigDecimal score) {
        if (score == null) {
            return 0;
        }
        if (score.compareTo(BigDecimal.valueOf(80)) >= 0) {
            return 10;
        }
        if (score.compareTo(BigDecimal.valueOf(60)) >= 0) {
            return 5;
        }
        return 0;
    }
}
