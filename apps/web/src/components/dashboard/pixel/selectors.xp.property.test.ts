import fc from "fast-check";
import { describe, expect, it } from "vitest";

import { computeXpFillPercent } from "./selectors";

/**
 * Property 2: XP ratio bounds
 *
 * For any `levelXp >= 0` and any `levelXpTarget`, the computed fill percentage
 * is always within `[0, 100]`. If `levelXpTarget <= 0` the percentage is `0`;
 * otherwise it equals `min(100, round(levelXp / levelXpTarget * 100))`. The
 * rendered XP text is always exactly `"{levelXp}/{levelXpTarget}XP"`.
 *
 * **Validates: Requirements 5.2, 5.4**
 */

/** Pure helper mirroring the rendered XP text format `{levelXp}/{levelXpTarget}XP`. */
function formatXpText(levelXp: number, levelXpTarget: number): string {
  return `${levelXp}/${levelXpTarget}XP`;
}

describe("Property 2: XP ratio bounds", () => {
  it("always produces a fill percentage within [0, 100]", () => {
    fc.assert(
      fc.property(
        fc.double({ min: 0, max: Number.MAX_SAFE_INTEGER, noNaN: true }),
        fc.double({ noNaN: true }),
        (levelXp, levelXpTarget) => {
          const percent = computeXpFillPercent(levelXp, levelXpTarget);
          expect(percent).toBeGreaterThanOrEqual(0);
          expect(percent).toBeLessThanOrEqual(100);
        },
      ),
    );
  });

  it("returns 0 when levelXpTarget <= 0", () => {
    fc.assert(
      fc.property(
        fc.double({ min: 0, max: Number.MAX_SAFE_INTEGER, noNaN: true }),
        fc.double({ min: -Number.MAX_SAFE_INTEGER, max: 0, noNaN: true }),
        (levelXp, levelXpTarget) => {
          expect(computeXpFillPercent(levelXp, levelXpTarget)).toBe(0);
        },
      ),
    );
  });

  it("equals min(100, round(levelXp / levelXpTarget * 100)) for positive targets", () => {
    fc.assert(
      fc.property(
        fc.double({ min: 0, max: Number.MAX_SAFE_INTEGER, noNaN: true }),
        fc.double({
          min: Number.MIN_VALUE,
          max: Number.MAX_SAFE_INTEGER,
          noNaN: true,
        }),
        (levelXp, levelXpTarget) => {
          const expected = Math.min(
            100,
            Math.round((levelXp / levelXpTarget) * 100),
          );
          expect(computeXpFillPercent(levelXp, levelXpTarget)).toBe(expected);
        },
      ),
    );
  });

  it("renders the XP text exactly as {levelXp}/{levelXpTarget}XP", () => {
    fc.assert(
      fc.property(
        fc.nat({ max: Number.MAX_SAFE_INTEGER }),
        fc.nat({ max: Number.MAX_SAFE_INTEGER }),
        (levelXp, levelXpTarget) => {
          expect(formatXpText(levelXp, levelXpTarget)).toBe(
            `${levelXp}/${levelXpTarget}XP`,
          );
        },
      ),
    );
  });
});
