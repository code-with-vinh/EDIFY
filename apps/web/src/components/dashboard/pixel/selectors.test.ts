import { describe, expect, it } from "vitest";

import type { AvatarEquipment } from "@/lib/avatar-api";
import type { CurrencyWallet } from "@/lib/currency-api";
import type { DashboardResponse } from "@/lib/progress-api";
import type { RankingSummary } from "@/lib/ranking-api";

import {
  DEFAULT_WEEKDAY_LABELS,
  WEEKDAY_COUNT,
  assembleDashboardViewModel,
  computeXpFillPercent,
  deriveWeekdays,
  selectResources,
  toNonNegativeInt,
} from "./selectors";

/**
 * Example-based unit tests for the pixel dashboard selectors.
 *
 * These complement the property-based suites (`selectors.weekday.property.test.ts`,
 * `selectors.xp.property.test.ts`) by pinning down specific, human-readable edge
 * cases called out in the design's "Unit tests (selectors)" testing strategy.
 *
 * Validates: Requirements 5.2, 5.3, 5.4, 4.6
 */

// --- Fixture builders ------------------------------------------------------

function makeRanking(overrides: Partial<RankingSummary> = {}): RankingSummary {
  return {
    todayPoints: 0,
    todayGlobalRank: null,
    todayFriendRank: null,
    weeklyPoints: 0,
    weeklyGlobalRank: null,
    weeklyFriendRank: null,
    totalPoints: 0,
    dailyBestRank: null,
    weeklyBestRank: null,
    currentStreak: 0,
    friendCount: 0,
    friendRequestCount: 0,
    level: 1,
    levelXp: 0,
    levelXpTarget: 100,
    recentRankingActivity: [],
    ...overrides,
  };
}

function makeWallet(overrides: Partial<CurrencyWallet> = {}): CurrencyWallet {
  return {
    id: 1,
    userId: "user-1",
    balance: 0,
    totalEarned: 0,
    totalSpent: 0,
    ...overrides,
  };
}

function makeDashboard(
  overrides: Partial<DashboardResponse> = {},
): DashboardResponse {
  return {
    welcomeMessage: "Xin chào",
    currentLevel: null,
    learningGoal: null,
    todayTarget: {},
    modules: [],
    progress: {
      learnedVocabularyCount: 0,
      completedLessonsByModule: {},
      recentScores: [],
      lastActivityAt: null,
      moduleCompletion: {},
      vocabulary: {
        studiedWords: 0,
        learnedWords: 0,
        masteredWords: 0,
        needsReviewWords: 0,
        hardWords: 0,
        bookmarkedWords: 0,
        reviewQueueCount: 0,
        knownWords: 0,
        unknownWords: 0,
        easyWords: 0,
        masteryPercentage: 0,
      },
      modules: [],
      recentScoreDetails: [],
      recentVocabularyQuizAttempts: [],
      lastActivities: [],
      lastActivityByModule: {},
      generatedAt: "2024-01-01T00:00:00Z",
    },
    nextActivity: {
      moduleType: "VOCABULARY",
      title: "Tiếp tục học",
      href: "/vocabulary",
    },
    lastActivities: [],
    vocabularyReview: {
      studiedWords: 0,
      learnedWords: 0,
      masteredWords: 0,
      needsReviewWords: 0,
      hardWords: 0,
      bookmarkedWords: 0,
      reviewQueueCount: 0,
      knownWords: 0,
      unknownWords: 0,
      easyWords: 0,
      masteryPercentage: 0,
    },
    ranking: makeRanking(),
    wallet: makeWallet(),
    avatarEquipment: [],
    ...overrides,
  };
}

// --- toNonNegativeInt ------------------------------------------------------

describe("toNonNegativeInt", () => {
  it("returns 0 for null, undefined, NaN, Infinity, and negatives", () => {
    expect(toNonNegativeInt(null)).toBe(0);
    expect(toNonNegativeInt(undefined)).toBe(0);
    expect(toNonNegativeInt(Number.NaN)).toBe(0);
    expect(toNonNegativeInt(Number.POSITIVE_INFINITY)).toBe(0);
    expect(toNonNegativeInt(-5)).toBe(0);
  });

  it("floors fractional values", () => {
    expect(toNonNegativeInt(3.9)).toBe(3);
    expect(toNonNegativeInt(0.4)).toBe(0);
  });
});

// --- deriveWeekdays: streak 0 / N / >7 (Req 4.6) ---------------------------

describe("deriveWeekdays edge cases", () => {
  it("streak 0 => all seven weekdays not completed", () => {
    const weekdays = deriveWeekdays(DEFAULT_WEEKDAY_LABELS, 0);
    expect(weekdays).toHaveLength(WEEKDAY_COUNT);
    expect(weekdays.every((day) => day.completed === false)).toBe(true);
  });

  it("streak 3 ending on T4 => T2, T3, and T4 are completed", () => {
    const weekdays = deriveWeekdays(DEFAULT_WEEKDAY_LABELS, 3, 2);
    expect(weekdays.map((day) => day.completed)).toEqual([
      true,
      true,
      true,
      false,
      false,
      false,
      false,
    ]);
    // Labels stay in T2..CN order regardless of completion.
    expect(weekdays.map((day) => day.label)).toEqual([
      ...DEFAULT_WEEKDAY_LABELS,
    ]);
  });

  it("streak greater than 7 (e.g. 10) => capped at 7 all completed", () => {
    const weekdays = deriveWeekdays(DEFAULT_WEEKDAY_LABELS, 10, 2);
    expect(weekdays).toHaveLength(WEEKDAY_COUNT);
    expect(weekdays.every((day) => day.completed === true)).toBe(true);
    expect(weekdays.filter((day) => day.completed).length).toBe(WEEKDAY_COUNT);
  });
});

// --- computeXpFillPercent (Req 5.2, 5.4) -----------------------------------

describe("computeXpFillPercent edge cases", () => {
  it("levelXpTarget = 0 => XP fill 0%", () => {
    expect(computeXpFillPercent(50, 0)).toBe(0);
  });

  it("levelXp > levelXpTarget => capped at 100%", () => {
    expect(computeXpFillPercent(250, 100)).toBe(100);
  });

  it("normal ratio rounds to nearest percent", () => {
    expect(computeXpFillPercent(50, 100)).toBe(50);
    expect(computeXpFillPercent(1, 3)).toBe(33);
  });

  it("negative target is treated as 0%", () => {
    expect(computeXpFillPercent(50, -100)).toBe(0);
  });
});

// --- selectResources (Req 5.3) ---------------------------------------------

describe("selectResources edge cases", () => {
  it("null wallet => coin 0", () => {
    const resources = selectResources({
      ranking: makeRanking({ totalPoints: 42 }),
      wallet: null,
    });
    expect(resources.coin).toBe(0);
    expect(resources.star).toBe(42);
  });

  it("coin maps from wallet.balance when a wallet exists", () => {
    const resources = selectResources({
      ranking: makeRanking({ totalPoints: 7 }),
      wallet: makeWallet({ balance: 125 }),
    });
    expect(resources.coin).toBe(125);
    expect(resources.star).toBe(7);
  });

  it("null ranking and null wallet => safe 0 defaults, no NaN/undefined", () => {
    const resources = selectResources({ ranking: null, wallet: null });
    expect(resources).toEqual({ star: 0, coin: 0 });
    for (const value of Object.values(resources)) {
      expect(Number.isInteger(value)).toBe(true);
      expect(Number.isNaN(value)).toBe(false);
    }
  });

  it("missing source fields (undefined totalPoints/balance) default to 0", () => {
    const resources = selectResources({
      // Cast through unknown to simulate a backend payload missing fields.
      ranking: { ...makeRanking(), totalPoints: undefined as unknown as number },
      wallet: { ...makeWallet(), balance: undefined as unknown as number },
    });
    expect(resources).toEqual({ star: 0, coin: 0 });
  });
});

// --- assembleDashboardViewModel end-to-end ---------------------------------

describe("assembleDashboardViewModel", () => {
  it("builds a complete view model from a representative response + profile", () => {
    const equipment: AvatarEquipment[] = [];
    const dashboard = makeDashboard({
      ranking: makeRanking({
        currentStreak: 3,
        level: 5,
        levelXp: 40,
        levelXpTarget: 100,
        totalPoints: 320,
      }),
      wallet: makeWallet({ balance: 88 }),
      avatarEquipment: equipment,
    });

    const viewModel = assembleDashboardViewModel(dashboard, {
      username: "linhpham",
      avatarUrl: "https://res.cloudinary.com/demo/avatar.png",
    });

    expect(viewModel.username).toBe("linhpham");
    expect(viewModel.avatarUrl).toBe("https://res.cloudinary.com/demo/avatar.png");
    expect(viewModel.avatarEquipment).toBe(equipment);
    expect(viewModel.streakCount).toBe(3);
    expect(viewModel.weekdays).toHaveLength(WEEKDAY_COUNT);
    expect(viewModel.weekdays.filter((day) => day.completed).length).toBe(3);
    expect(viewModel.level).toBe(5);
    expect(viewModel.levelXp).toBe(40);
    expect(viewModel.levelXpTarget).toBe(100);
    expect(viewModel.resources).toEqual({ star: 320, coin: 88 });
  });

  it("handles null ranking and null wallet with safe defaults", () => {
    const dashboard = makeDashboard({
      ranking: null,
      wallet: null,
      avatarEquipment: undefined as unknown as AvatarEquipment[],
    });

    const viewModel = assembleDashboardViewModel(dashboard, {
      username: "newuser",
      avatarUrl: null,
    });

    expect(viewModel.avatarUrl).toBeNull();
    expect(viewModel.streakCount).toBe(0);
    expect(viewModel.weekdays.every((day) => day.completed === false)).toBe(
      true,
    );
    expect(viewModel.level).toBe(0);
    expect(viewModel.levelXp).toBe(0);
    expect(viewModel.levelXpTarget).toBe(0);
    expect(viewModel.resources).toEqual({ star: 0, coin: 0 });
    expect(viewModel.avatarEquipment).toEqual([]);
  });
});
