package com.edify.api.ranking;

import org.springframework.stereotype.Component;

/**
 * Maps total XP to a level. Advancing from level L to L+1 costs {@code 100 * L} XP,
 * so the curve gently steepens (L1->L2 = 100, L2->L3 = 200, ...). The cumulative XP
 * required to *start* level L is {@code 50 * (L - 1) * L}.
 */
@Component
public class LevelService {

    public LevelInfo forXp(int totalXp) {
        int safeXp = Math.max(0, totalXp);
        int level = 1;
        while (startXp(level + 1) <= safeXp) {
            level++;
        }
        int currentStart = startXp(level);
        int nextStart = startXp(level + 1);
        return new LevelInfo(level, safeXp - currentStart, nextStart - currentStart, safeXp);
    }

    private int startXp(int level) {
        return 50 * (level - 1) * level;
    }
}
