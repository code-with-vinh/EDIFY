import type { UserProfile } from "@/lib/auth-api";
import type { DashboardResponse } from "@/lib/progress-api";

import type { DashboardViewModel, WeekdayState } from "./types";

/**
 * Pure view-model selectors for the pixel dashboard.
 *
 * These functions adapt the existing API responses (`DashboardResponse` +
 * `UserProfile`) into panel-ready shapes. They contain no React, no I/O, and
 * no date side effects, so they can be unit/property tested in isolation.
 *
 * Source-field mapping (single source of truth for the dashboard):
 *   - streakCount   <- DashboardResponse.ranking.currentStreak
 *   - level         <- DashboardResponse.ranking.level
 *   - levelXp       <- DashboardResponse.ranking.levelXp
 *   - levelXpTarget <- DashboardResponse.ranking.levelXpTarget
 *   - resources.coin <- DashboardResponse.wallet.balance (Bánh Mì)
 *   - resources.star <- DashboardResponse.ranking.totalPoints
 *   - username       <- UserProfile.username
 *   - avatarUrl      <- UserProfile.avatarUrl
 *   - avatarEquipment <- DashboardResponse.avatarEquipment
 */

/** Number of weekday indicators rendered by the streak panel. */
export const WEEKDAY_COUNT = 7;

/**
 * Default Vietnamese weekday labels in render order (T2..CN). Labels normally
 * come from the active-locale dictionary; this constant is a decoupled
 * fallback so the derivation can run without a dictionary in tests.
 */
export const DEFAULT_WEEKDAY_LABELS: readonly string[] = [
  "T2",
  "T3",
  "T4",
  "T5",
  "T6",
  "T7",
  "CN",
];

/**
 * Coerce any value into a finite, non-negative integer. Non-finite values
 * (`NaN`, `Infinity`), `null`/`undefined`, and negatives all collapse to `0`.
 * Fractional values are floored.
 */
export function toNonNegativeInt(value: unknown): number {
  const numeric = typeof value === "number" ? value : Number(value);
  if (!Number.isFinite(numeric) || numeric <= 0) {
    return 0;
  }
  return Math.floor(numeric);
}

/**
 * The weekday index of "today" in the dashboard's render order (Mon..Sun, i.e.
 * `T2..CN`), where Monday is `0` and Sunday is `6`.
 *
 * `Date.getDay()` returns Sunday=0..Saturday=6, so we rotate it into the
 * Monday-first window the streak panel uses.
 */
export function currentWeekdayIndex(date: Date = new Date()): number {
  return (date.getDay() + 6) % 7;
}

/**
 * Derive the seven weekday indicators from a streak count.
 *
 * Contract (Property 1 — weekday count invariant):
 *   - The result always has length 7, in the same order as `labels`
 *     (T2..CN for Vietnamese, Mon..Sun for English).
 *   - The completed days are the `min(streakCount, 7)` calendar days ending at
 *     today's weekday, so the highlighted circles line up with the real day of
 *     week instead of always filling the end of the row.
 *   - The number of `completed === true` entries equals
 *     `min(streakCount, 7)`.
 *   - When `streakCount === 0`, no entry is completed.
 *
 * Labels are attached as provided so label resolution stays decoupled from
 * completion logic.
 *
 * @param labels length-7 array of locale-resolved weekday labels in render order
 * @param streakCount current streak length (any value; coerced to a safe integer)
 */
export function deriveWeekdays(
  labels: readonly string[],
  streakCount: number,
  todayIndex = currentWeekdayIndex(),
): WeekdayState[] {
  const completedDays = Math.min(toNonNegativeInt(streakCount), WEEKDAY_COUNT);
  const safeTodayIndex =
    Number.isFinite(todayIndex) && todayIndex >= 0
      ? Math.floor(todayIndex) % WEEKDAY_COUNT
      : currentWeekdayIndex();
  const completedIndexes = new Set<number>();

  for (let offset = 0; offset < completedDays; offset += 1) {
    completedIndexes.add((safeTodayIndex - offset + WEEKDAY_COUNT) % WEEKDAY_COUNT);
  }

  const result: WeekdayState[] = [];
  for (let index = 0; index < WEEKDAY_COUNT; index += 1) {
    result.push({
      label: labels[index] ?? "",
      completed: completedIndexes.has(index),
    });
  }
  return result;
}

/**
 * Map a dashboard response onto the two resource counters.
 *
 * Contract (Property 3 — resource non-negativity and mapping):
 *   - Returns three finite, non-negative integers.
 *   - `coin === wallet.balance` when a wallet exists, `0` when it is null.
 *   - Missing source fields default to `0`, never `NaN`/`undefined`.
 */
export function selectResources(
  dashboard: Pick<DashboardResponse, "ranking" | "wallet">,
): DashboardViewModel["resources"] {
  return {
    star: toNonNegativeInt(dashboard.ranking?.totalPoints),
    coin: toNonNegativeInt(dashboard.wallet?.balance),
  };
}

/**
 * Compute the XP progress-bar fill percentage.
 *
 * Contract (Property 2 — XP ratio bounds):
 *   - Always within `[0, 100]`.
 *   - `0` when `levelXpTarget <= 0`.
 *   - Otherwise `min(100, round(levelXp / levelXpTarget * 100))`.
 */
export function computeXpFillPercent(
  levelXp: number,
  levelXpTarget: number,
): number {
  if (!Number.isFinite(levelXpTarget) || levelXpTarget <= 0) {
    return 0;
  }
  const safeXp = Number.isFinite(levelXp) && levelXp > 0 ? levelXp : 0;
  const percent = Math.round((safeXp / levelXpTarget) * 100);
  return Math.max(0, Math.min(100, percent));
}

/**
 * Assemble the full {@link DashboardViewModel} from a dashboard response and
 * the current user's profile. Weekday labels are injected so label resolution
 * (dictionary / locale) stays the caller's responsibility.
 *
 * @param dashboard the `GET /api/v1/me/dashboard` response
 * @param profile the `GET /api/v1/me` profile (current user)
 * @param weekdayLabels length-7 locale-resolved labels in render order
 */
export function assembleDashboardViewModel(
  dashboard: DashboardResponse,
  profile: Pick<UserProfile, "username" | "avatarUrl">,
  weekdayLabels: readonly string[] = DEFAULT_WEEKDAY_LABELS,
): DashboardViewModel {
  const ranking = dashboard.ranking;
  const streakCount = toNonNegativeInt(ranking?.currentStreak);
  const placement = dashboard.placement;

  return {
    username: profile.username,
    avatarUrl: profile.avatarUrl ?? null,
    avatarEquipment: dashboard.avatarEquipment ?? [],
    streakCount,
    weekdays: deriveWeekdays(weekdayLabels, streakCount),
    level: toNonNegativeInt(ranking?.level),
    levelXp: toNonNegativeInt(ranking?.levelXp),
    levelXpTarget: toNonNegativeInt(ranking?.levelXpTarget),
    resources: selectResources(dashboard),
    skillLevels: {
      NGHE: placement?.skillLevels.LISTENING,
      DOC: placement?.skillLevels.READING,
      VOCAB: placement?.skillLevels.VOCABULARY,
      GRAMMAR: placement?.skillLevels.GRAMMAR,
    },
  };
}
