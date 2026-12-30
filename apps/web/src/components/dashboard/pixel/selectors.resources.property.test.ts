import fc from "fast-check";
import { describe, expect, it } from "vitest";

import type { DashboardResponse } from "@/lib/progress-api";

import { selectResources, toNonNegativeInt } from "./selectors";

/**
 * Property 3: Resource non-negativity and mapping
 *
 * For any `DashboardResponse`-like input, the resource selector returns three
 * finite, non-negative integers `{ star, coin }`, with
 * `coin === wallet.balance` when a wallet exists and `0` when it is null.
 * Missing source fields default to `0` rather than `NaN`/`undefined`.
 *
 * **Validates: Requirements 5.3**
 */

/**
 * Arbitrary "messy" numeric value covering the inputs that can flow in from a
 * backend response: negatives, floats, very large magnitudes, and the
 * non-finite outliers `NaN`, `+Infinity`, and `-Infinity`.
 */
const messyNumber = fc.oneof(
  fc.double({ noDefaultInfinity: false }),
  fc.integer(),
  fc.double({ min: -1e12, max: 1e12, noNaN: true }),
  fc.double({ min: -1, max: 1, noNaN: true }),
  fc.constant(Number.NaN),
  fc.constant(Number.POSITIVE_INFINITY),
  fc.constant(Number.NEGATIVE_INFINITY),
);

/** A numeric field that may also be missing (`null`/`undefined`). */
const maybeNumber = fc.oneof(
  messyNumber,
  fc.constant(null),
  fc.constant(undefined),
);

/** `ranking` is either null or an object whose `totalPoints` may be messy/missing. */
const rankingArb = fc.oneof(
  fc.constant(null),
  fc.record({ totalPoints: maybeNumber }),
);

/** `wallet` is either null or an object whose `balance` may be messy/missing. */
const walletArb = fc.oneof(
  fc.constant(null),
  fc.record({ balance: maybeNumber }),
);

/**
 * Build the slice of `DashboardResponse` the selector actually reads. The
 * selector only touches `ranking` and `wallet`, so partial shapes are valid at
 * runtime; the cast keeps the test honest about the public contract.
 */
const dashboardSliceArb = fc.record({
  ranking: rankingArb,
  wallet: walletArb,
}) as fc.Arbitrary<Pick<DashboardResponse, "ranking" | "wallet">>;

function isFiniteNonNegativeInt(value: number): boolean {
  return Number.isInteger(value) && Number.isFinite(value) && value >= 0;
}

describe("Property 3: Resource non-negativity and mapping (selectResources)", () => {
  it("always returns two finite, non-negative integers", () => {
    fc.assert(
      fc.property(dashboardSliceArb, (dashboard) => {
        const { star, coin } = selectResources(dashboard);
        expect(isFiniteNonNegativeInt(star)).toBe(true);
        expect(isFiniteNonNegativeInt(coin)).toBe(true);
      }),
    );
  });

  it("maps coin to the non-negative integer coercion of wallet.balance, and 0 when wallet is null", () => {
    fc.assert(
      fc.property(dashboardSliceArb, (dashboard) => {
        const { coin } = selectResources(dashboard);
        if (dashboard.wallet == null) {
          expect(coin).toBe(0);
        } else {
          expect(coin).toBe(toNonNegativeInt(dashboard.wallet.balance));
        }
      }),
    );
  });

  it("maps star to the non-negative integer coercion of ranking.totalPoints, and 0 when ranking is null", () => {
    fc.assert(
      fc.property(dashboardSliceArb, (dashboard) => {
        const { star } = selectResources(dashboard);
        if (dashboard.ranking == null) {
          expect(star).toBe(0);
        } else {
          expect(star).toBe(toNonNegativeInt(dashboard.ranking.totalPoints));
        }
      }),
    );
  });

  it("never produces NaN, Infinity, or undefined for any resource", () => {
    fc.assert(
      fc.property(dashboardSliceArb, (dashboard) => {
        const resources = selectResources(dashboard);
        for (const value of Object.values(resources)) {
          expect(value).not.toBeUndefined();
          expect(Number.isNaN(value)).toBe(false);
          expect(Number.isFinite(value)).toBe(true);
        }
      }),
    );
  });
});
