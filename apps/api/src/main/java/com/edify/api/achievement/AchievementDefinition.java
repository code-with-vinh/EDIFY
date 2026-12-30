package com.edify.api.achievement;

import java.util.List;

/**
 * Achievement catalog (definitions live in code; only unlocks are persisted).
 * Each achievement unlocks when {@code metric >= threshold} and grants Nón Lá.
 */
public enum AchievementDefinition {

    FIRST_STEPS("First steps", "Earn your first XP.", "Sparkles", AchievementMetric.TOTAL_XP, 1, 5),
    XP_100("Getting warmed up", "Reach 100 total XP.", "Flame", AchievementMetric.TOTAL_XP, 100, 10),
    XP_500("XP collector", "Reach 500 total XP.", "Star", AchievementMetric.TOTAL_XP, 500, 25),
    XP_1000("XP machine", "Reach 1,000 total XP.", "Zap", AchievementMetric.TOTAL_XP, 1000, 50),

    LEVEL_3("Rising learner", "Reach level 3.", "TrendingUp", AchievementMetric.LEVEL, 3, 15),
    LEVEL_5("Seasoned learner", "Reach level 5.", "Award", AchievementMetric.LEVEL, 5, 30),
    LEVEL_10("Veteran learner", "Reach level 10.", "Crown", AchievementMetric.LEVEL, 10, 75),

    STREAK_3("Consistent", "Keep a 3-day study streak.", "CalendarCheck", AchievementMetric.STREAK_DAYS, 3, 10),
    STREAK_7("On fire", "Keep a 7-day study streak.", "Flame", AchievementMetric.STREAK_DAYS, 7, 25),
    STREAK_30("Unstoppable", "Keep a 30-day study streak.", "Trophy", AchievementMetric.STREAK_DAYS, 30, 100),

    QUIZ_5("Quiz starter", "Complete 5 vocabulary quizzes.", "ListChecks", AchievementMetric.QUIZZES_COMPLETED, 5, 15),
    QUIZ_25("Quiz pro", "Complete 25 vocabulary quizzes.", "ClipboardCheck", AchievementMetric.QUIZZES_COMPLETED, 25, 40),

    WORDS_25("Word builder", "Master 25 vocabulary words.", "BookOpen", AchievementMetric.WORDS_MASTERED, 25, 20),
    WORDS_100("Word master", "Master 100 vocabulary words.", "GraduationCap", AchievementMetric.WORDS_MASTERED, 100, 60);

    private final String title;
    private final String description;
    private final String icon;
    private final AchievementMetric metric;
    private final int threshold;
    private final int nonLaReward;

    AchievementDefinition(String title, String description, String icon, AchievementMetric metric, int threshold, int nonLaReward) {
        this.title = title;
        this.description = description;
        this.icon = icon;
        this.metric = metric;
        this.threshold = threshold;
        this.nonLaReward = nonLaReward;
    }

    public String code() { return name(); }
    public String title() { return title; }
    public String description() { return description; }
    public String icon() { return icon; }
    public AchievementMetric metric() { return metric; }
    public int threshold() { return threshold; }
    public int nonLaReward() { return nonLaReward; }

    public static List<AchievementDefinition> ordered() {
        return List.of(values());
    }
}
