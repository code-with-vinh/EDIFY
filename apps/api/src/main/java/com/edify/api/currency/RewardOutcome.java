package com.edify.api.currency;

/**
 * Totals granted by a reward action: XP (ranking) and Nón Lá (currency).
 * Used to surface "+X XP, +Y Nón Lá" feedback after an activity.
 */
public record RewardOutcome(int xpEarned, int nonLaEarned) {

    public static final RewardOutcome NONE = new RewardOutcome(0, 0);

    public RewardOutcome plus(RewardOutcome other) {
        return new RewardOutcome(xpEarned + other.xpEarned, nonLaEarned + other.nonLaEarned);
    }
}
