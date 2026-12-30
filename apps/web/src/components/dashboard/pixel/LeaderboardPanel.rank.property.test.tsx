import { cleanup, render } from "@testing-library/react";
import fc from "fast-check";
import { describe, expect, it } from "vitest";

import type { LeaderboardEntry, LeaderboardScope } from "@/lib/ranking-api";

import { LanguageProvider } from "./LanguageProvider";
import { LeaderboardPanel } from "./LeaderboardPanel";

/**
 * Property 5: Leaderboard rank/medal mapping.
 *
 * For any list of entries, the panel renders at most six ranked rows; a row at
 * rank position 1, 2, or 3 renders a medal indicator and a row at position 4–6
 * renders a numeric position. The current-user row is rendered exactly once and
 * is never merged into the top-six list, even when the user's rank is outside
 * the top six.
 *
 * **Validates: Requirements 8.3, 8.4, 8.6**
 */

const SCOPE: LeaderboardScope = "GLOBAL";

/** Class applied to every leaderboard row. */
const ROW_CLASS = "pixel-leaderboard__row";
/** Class applied only to the separate, highlighted current-user row. */
const SELF_ROW_CLASS = "pixel-leaderboard__row--self";
/** Class applied to the ranked list container (`<ol>`). */
const LIST_CLASS = "pixel-leaderboard__list";

/**
 * Arbitrary leaderboard entry. `rankPosition` is supplied by the caller so we
 * can independently vary the current user's standing (in vs. outside top six).
 */
function entryArb(rankArb: fc.Arbitrary<number | null>): fc.Arbitrary<LeaderboardEntry> {
  return fc.record({
    userId: fc.string({ minLength: 1, maxLength: 8 }),
    displayName: fc.string({ minLength: 1, maxLength: 24 }),
    avatarUrl: fc.option(fc.webUrl(), { nil: null }),
    level: fc.option(fc.string({ maxLength: 4 }), { nil: null }),
    rankPosition: rankArb,
    points: fc.nat({ max: 100_000 }),
    completedActivities: fc.nat({ max: 1_000 }),
    activeDays: fc.nat({ max: 365 }),
    streak: fc.option(fc.nat({ max: 365 }), { nil: null }),
    currentStudent: fc.boolean(),
  });
}

// Ranked entries: rank position is incidental (the panel derives the displayed
// position from list order), so allow any value including null.
const rankedEntryArb = entryArb(
  fc.option(fc.integer({ min: 1, max: 1_000 }), { nil: null }),
);

// Arbitrary list of 0..10 entries so we exercise both the under-six and the
// "more than six → sliced to six" cases.
const entriesArb = fc.array(rankedEntryArb, { minLength: 0, maxLength: 10 });

// The current user: sometimes null, sometimes ranked inside the top six, and
// frequently ranked well outside it.
const currentUserArb = fc.option(
  entryArb(
    fc.oneof(
      fc.integer({ min: 1, max: 6 }), // inside top six
      fc.integer({ min: 7, max: 5_000 }), // outside top six
      fc.constant<number | null>(null), // unknown rank
    ),
  ),
  { nil: null },
);

/** Render the panel inside the language provider it depends on. */
function renderPanel(entries: LeaderboardEntry[], currentUser: LeaderboardEntry | null) {
  // Guarantee unique React keys without constraining the generated data.
  const keyedEntries = entries.map((entry, index) => ({ ...entry, userId: `entry-${index}` }));
  const keyedCurrentUser = currentUser ? { ...currentUser, userId: "current-user" } : null;

  return render(
    <LanguageProvider>
      <LeaderboardPanel
        scope={SCOPE}
        onScopeChange={() => {}}
        period="WEEKLY"
        onPeriodChange={() => {}}
        entries={keyedEntries}
        currentUser={keyedCurrentUser}
        status="ready"
      />
    </LanguageProvider>,
  );
}

describe("Property 5: leaderboard rank/medal mapping", () => {
  it("renders at most six ranked rows with medals for 1–3 and numbers for 4–6, and exactly one separate current-user row", () => {
    fc.assert(
      fc.property(entriesArb, currentUserArb, (entries, currentUser) => {
        const { container } = renderPanel(entries, currentUser);

        try {
          const list = container.querySelector(`.${LIST_CLASS}`);
          const rankedRows = list
            ? Array.from(list.querySelectorAll<HTMLElement>(`:scope > .${ROW_CLASS}`))
            : [];

          // At most six ranked rows; exactly min(entries.length, 6).
          const expectedRanked = Math.min(entries.length, 6);
          expect(rankedRows.length).toBe(expectedRanked);

          // Rank/medal mapping is driven by list order (position = index + 1).
          rankedRows.forEach((row, index) => {
            const position = index + 1;
            const medal = row.querySelector(".pixel-leaderboard__rank--medal");
            const numeric = row.querySelector(".pixel-leaderboard__rank--number");

            if (position <= 3) {
              // Positions 1–3 render a medal indicator labelled "#1".."#3".
              expect(medal).not.toBeNull();
              expect(medal?.getAttribute("aria-label")).toBe(`#${position}`);
              expect(numeric).toBeNull();
            } else {
              // Positions 4–6 render the numeric position, no medal.
              expect(medal).toBeNull();
              expect(numeric).not.toBeNull();
              expect(numeric?.textContent).toBe(String(position));
            }
          });

          // The current-user row is rendered exactly once when present, and
          // never at all when absent.
          const selfRows = container.querySelectorAll(`.${SELF_ROW_CLASS}`);
          expect(selfRows.length).toBe(currentUser ? 1 : 0);

          // The current-user row is never merged into the top-six ranked list,
          // even when the user's rank falls outside the top six.
          if (list) {
            expect(list.querySelector(`.${SELF_ROW_CLASS}`)).toBeNull();
          }
        } finally {
          // Reset the DOM between generated runs within this single test.
          cleanup();
        }
      }),
      { numRuns: 25 },
    );
  });
});
