package com.edify.api.ranking;

/**
 * Snapshot of a learner's level derived from total earned XP.
 *
 * @param level        current level (starts at 1)
 * @param levelXp      XP accumulated within the current level
 * @param levelXpTarget XP required to advance from the current level to the next
 * @param totalXp      total lifetime XP
 */
public record LevelInfo(int level, int levelXp, int levelXpTarget, int totalXp) {
}
