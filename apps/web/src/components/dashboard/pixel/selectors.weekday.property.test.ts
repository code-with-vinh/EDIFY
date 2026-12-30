import fc from "fast-check";
import { describe, expect, it } from "vitest";

import {
  DEFAULT_WEEKDAY_LABELS,
  WEEKDAY_COUNT,
  deriveWeekdays,
} from "./selectors";

/**
 * Property 1: Weekday count invariant
 *
 * For any non-negative integer `streakCount`, the derived weekdays array
 * always has length 7, the number of `completed === true` entries equals
 * `min(streakCount, 7)`, and when `streakCount === 0` no entry is completed.
 * The rendered labels follow the provided order exactly, for both Vietnamese
 * ("T2".."CN") and English ("Mon".."Sun") label arrays.
 *
 * Validates: Requirements 4.3, 4.4, 4.5, 4.6
 */

const VIETNAMESE_LABELS: readonly string[] = DEFAULT_WEEKDAY_LABELS;
const ENGLISH_LABELS: readonly string[] = [
  "Mon",
  "Tue",
  "Wed",
  "Thu",
  "Fri",
  "Sat",
  "Sun",
];

describe("Property 1: Weekday count invariant (deriveWeekdays)", () => {
  it("always returns a length-7 array for any non-negative streak count", () => {
    fc.assert(
      fc.property(fc.nat(), (streakCount) => {
        const vi = deriveWeekdays(VIETNAMESE_LABELS, streakCount);
        const en = deriveWeekdays(ENGLISH_LABELS, streakCount);
        expect(vi).toHaveLength(WEEKDAY_COUNT);
        expect(en).toHaveLength(WEEKDAY_COUNT);
      }),
    );
  });

  it("has a completed count equal to min(streakCount, 7)", () => {
    fc.assert(
      fc.property(fc.nat(), (streakCount) => {
        const expectedCompleted = Math.min(streakCount, WEEKDAY_COUNT);
        for (const labels of [VIETNAMESE_LABELS, ENGLISH_LABELS]) {
          const weekdays = deriveWeekdays(labels, streakCount);
          const completedCount = weekdays.filter(
            (day) => day.completed === true,
          ).length;
          expect(completedCount).toBe(expectedCompleted);
        }
      }),
    );
  });

  it("marks no entry completed when streakCount is 0", () => {
    for (const labels of [VIETNAMESE_LABELS, ENGLISH_LABELS]) {
      const weekdays = deriveWeekdays(labels, 0);
      expect(weekdays).toHaveLength(WEEKDAY_COUNT);
      expect(weekdays.every((day) => day.completed === false)).toBe(true);
    }
  });

  it("completes min(streakCount, 7) days ending at the supplied today index", () => {
    fc.assert(
      fc.property(fc.nat(), fc.integer({ min: 0, max: 6 }), (streakCount, todayIndex) => {
        const completedDays = Math.min(streakCount, WEEKDAY_COUNT);
        const expectedIndexes = new Set<number>();
        for (let offset = 0; offset < completedDays; offset += 1) {
          expectedIndexes.add((todayIndex - offset + WEEKDAY_COUNT) % WEEKDAY_COUNT);
        }
        const weekdays = deriveWeekdays(VIETNAMESE_LABELS, streakCount, todayIndex);
        weekdays.forEach((day, index) => {
          expect(day.completed).toBe(expectedIndexes.has(index));
        });
      }),
    );
  });

  it("preserves the provided label order exactly for Vietnamese and English", () => {
    fc.assert(
      fc.property(fc.nat(), (streakCount) => {
        const vi = deriveWeekdays(VIETNAMESE_LABELS, streakCount);
        const en = deriveWeekdays(ENGLISH_LABELS, streakCount);
        expect(vi.map((day) => day.label)).toEqual([...VIETNAMESE_LABELS]);
        expect(en.map((day) => day.label)).toEqual([...ENGLISH_LABELS]);
      }),
    );
  });
});
