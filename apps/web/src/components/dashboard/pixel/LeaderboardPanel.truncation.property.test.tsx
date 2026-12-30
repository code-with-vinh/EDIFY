import { cleanup, render } from "@testing-library/react";
import fc from "fast-check";
import { afterEach, describe, expect, it } from "vitest";

import type { LeaderboardEntry } from "@/lib/ranking-api";

import { LanguageProvider } from "./LanguageProvider";
import { LeaderboardPanel } from "./LeaderboardPanel";

/**
 * Property 6: Username truncation safety.
 *
 * For any username string of any length, a leaderboard row never overflows its
 * container: text beyond the available width is ellipsis-truncated and the
 * rendered row height stays constant regardless of username length.
 *
 * jsdom does not perform real layout, so pixel-level overflow and exact row
 * height cannot be measured here (that belongs to visual QA). Instead this test
 * asserts the truncation *contract* structurally, which is what guarantees the
 * CSS truncation works:
 *   - the username cell exists and carries the `pixel-leaderboard__name`
 *     truncation class (which declares
 *     `overflow:hidden; white-space:nowrap; text-overflow:ellipsis; min-width:0`);
 *   - the FULL username is present in the DOM text (truncation is CSS-only, the
 *     DOM is never pre-truncated) so screen readers and copy/paste keep the
 *     whole value;
 *   - the cell exposes a `title` attribute equal to the username so the full
 *     value is available on hover;
 *   - every row uses the same constant-height row class, so row height does not
 *     vary with username length.
 *
 * **Validates: Requirements 8.7**
 */

afterEach(() => {
  cleanup();
});

/** Render the panel inside the language provider the component requires. */
function renderPanel(ui: React.ReactElement) {
  return render(<LanguageProvider>{ui}</LanguageProvider>);
}

/** Build a valid leaderboard entry, overriding only the fields under test. */
function makeEntry(overrides: Partial<LeaderboardEntry> & { displayName: string }): LeaderboardEntry {
  return {
    userId: "user-1",
    displayName: overrides.displayName,
    avatarUrl: null,
    level: null,
    rankPosition: 1,
    points: 0,
    completedActivities: 0,
    activeDays: 0,
    streak: null,
    currentStudent: false,
    ...overrides,
  };
}

/**
 * Usernames of every shape that could threaten truncation: ordinary strings,
 * full-unicode strings (diacritics / emoji / CJK), very long strings, and long
 * unbroken strings with no spaces (the classic overflow case).
 */
const usernameArb: fc.Arbitrary<string> = fc.oneof(
  fc.string({ minLength: 1, maxLength: 40 }),
  // Full-unicode graphemes (diacritics / emoji / CJK).
  fc.string({ unit: "grapheme", minLength: 1, maxLength: 60 }),
  // Very long string, may include spaces.
  fc.string({ minLength: 200, maxLength: 400 }),
  // Long unbroken token with no whitespace (worst case for overflow).
  fc
    .array(fc.constantFrom(..."abcdefghijklmnopqrstuvwxyzÀÁÂÃàáâãĐđ0123456789".split("")), {
      minLength: 120,
      maxLength: 260,
    })
    .map((chars) => chars.join("")),
);

describe("Property 6: username truncation safety", () => {
  it("keeps the full username in the DOM, marked for CSS ellipsis truncation, at a constant row height", () => {
    fc.assert(
      fc.property(usernameArb, (username) => {
        cleanup();
        const entry = makeEntry({ displayName: username });
        const { container } = renderPanel(
          <LeaderboardPanel
            scope="GLOBAL"
            onScopeChange={() => {}}
            period="WEEKLY"
            onPeriodChange={() => {}}
            entries={[entry]}
            currentUser={null}
            status="ready"
          />,
        );

        const nameCell = container.querySelector<HTMLElement>(".pixel-leaderboard__name");

        // The truncation-bearing cell must exist and carry the contract class.
        expect(nameCell).not.toBeNull();
        expect(nameCell!.classList.contains("pixel-leaderboard__name")).toBe(true);

        // The DOM holds the FULL username (truncation is purely CSS, never a
        // pre-trimmed string), so the value stays accessible/selectable.
        expect(nameCell!.textContent).toBe(username);

        // The full value is exposed on hover via the title attribute.
        expect(nameCell!.getAttribute("title")).toBe(username);

        // The row uses the shared constant-height row class.
        const row = nameCell!.closest("li");
        expect(row).not.toBeNull();
        expect(row!.classList.contains("pixel-leaderboard__row")).toBe(true);
      }),
      { numRuns: 20 },
    );
  });

  it("renders every row with the same constant-height row class regardless of username length", () => {
    const lengthPairArb = fc.tuple(
      fc.string({ minLength: 1, maxLength: 5 }),
      fc
        .array(fc.constantFrom(..."abcdefghijklmnopqrstuvwxyz".split("")), { minLength: 150, maxLength: 250 })
        .map((chars) => chars.join("")),
    );

    fc.assert(
      fc.property(lengthPairArb, ([shortName, longName]) => {
        cleanup();
        const entries: LeaderboardEntry[] = [
          makeEntry({ userId: "short", displayName: shortName, rankPosition: 1, points: 10 }),
          makeEntry({ userId: "long", displayName: longName, rankPosition: 2, points: 5 }),
        ];
        const currentUser = makeEntry({
          userId: "self",
          displayName: longName,
          rankPosition: 99,
          points: 1,
        });

        const { container } = renderPanel(
          <LeaderboardPanel
            scope="GLOBAL"
            onScopeChange={() => {}}
            period="WEEKLY"
            onPeriodChange={() => {}}
            entries={entries}
            currentUser={currentUser}
            status="ready"
          />,
        );

        const rows = Array.from(container.querySelectorAll<HTMLElement>(".pixel-leaderboard__row"));
        // Two ranked rows + one separate current-user row (Req 8.6).
        expect(rows.length).toBe(3);

        // Constant row height is CSS-driven: every row shares the same base row
        // class, and each carries a truncation-bearing name cell with the full
        // value preserved. Exact-pixel height parity needs visual QA.
        for (const row of rows) {
          expect(row.classList.contains("pixel-leaderboard__row")).toBe(true);
          const nameCell = row.querySelector(".pixel-leaderboard__name");
          expect(nameCell).not.toBeNull();
        }
      }),
      { numRuns: 20 },
    );
  });
});
