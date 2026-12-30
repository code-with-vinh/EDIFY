import { cleanup, render } from "@testing-library/react";
import fc from "fast-check";
import { afterEach, describe, expect, it } from "vitest";

import type { AvatarEquipment } from "@/lib/avatar-api";
import type { LeaderboardEntry, LeaderboardScope } from "@/lib/ranking-api";

import { messages } from "./i18n";
import type { Locale } from "./i18n-storage";
import { deriveWeekdays } from "./selectors";
import { LanguageProvider } from "./LanguageProvider";
import { LanguageSwitcher } from "./LanguageSwitcher";
import { PixelDashboardShell } from "./PixelDashboardShell";
import { MascotPanel } from "./MascotPanel";
import { StreakPanel } from "./StreakPanel";
import { CharacterPanel } from "./CharacterPanel";
import { SkillCityPanel } from "./SkillCityPanel";
import { HintBar } from "./HintBar";
import { LeaderboardPanel } from "./LeaderboardPanel";
import type { PanelStatus } from "./types";

/**
 * Property 9: No annotation leakage.
 *
 * No rendered text node anywhere in the assembled dashboard surface begins with
 * the designer-annotation prefix `"NOTE:"` (after trimming leading whitespace).
 * The wireframe in `docs/layout.md` uses `NOTE:` lines as designer guidance;
 * none of them must ever reach the rendered interface (Req 11.3).
 *
 * The test composes the real shell (toolbar language switcher + all six panels:
 * Mascot + Streak + Character + SkillCity + Hint + Leaderboard) inside a
 * `LanguageProvider`, exactly as the page does. It varies the active locale
 * (vi/en — exercising both dictionaries) and every data-bound panel's status
 * (loading/error/ready) and data via fast-check, then walks every rendered text
 * node and asserts none begin with `"NOTE:"`.
 *
 * **Validates: Requirement 11.3**
 */

const LANG_KEY = "edify.lang";

/** The designer-annotation prefix that must never leak into the UI. */
const ANNOTATION_PREFIX = "NOTE:";

const localeArb: fc.Arbitrary<Locale> = fc.constantFrom("vi", "en");
const statusArb: fc.Arbitrary<PanelStatus> = fc.constantFrom("loading", "error", "ready");
const scopeArb: fc.Arbitrary<LeaderboardScope> = fc.constantFrom("GLOBAL", "FRIENDS");

/**
 * Free-text strings (usernames) constrained so they never themselves begin with
 * the annotation prefix. This keeps the property focused on the dashboard's own
 * chrome rather than failing on user-supplied data that happens to look like an
 * annotation.
 */
const safeTextArb: fc.Arbitrary<string> = fc
  .string({ minLength: 0, maxLength: 40 })
  .filter((s) => !s.trimStart().startsWith(ANNOTATION_PREFIX));

/** A single leaderboard entry with a stable, valid shape. */
function entryArb(): fc.Arbitrary<LeaderboardEntry> {
  return fc.record({
    userId: fc.uuid(),
    displayName: safeTextArb,
    avatarUrl: fc.constant(null),
    level: fc.constant(null),
    rankPosition: fc.option(fc.integer({ min: 1, max: 50 }), { nil: null }),
    points: fc.nat({ max: 99999 }),
    completedActivities: fc.nat({ max: 999 }),
    activeDays: fc.nat({ max: 999 }),
    streak: fc.option(fc.nat({ max: 999 }), { nil: null }),
    currentStudent: fc.boolean(),
  });
}

/** Locale-resolved weekday labels in render order (T2..CN / Mon..Sun). */
function weekdayLabels(locale: Locale): string[] {
  const m = messages[locale];
  return [
    m["weekday.mon"],
    m["weekday.tue"],
    m["weekday.wed"],
    m["weekday.thu"],
    m["weekday.fri"],
    m["weekday.sat"],
    m["weekday.sun"],
  ];
}

type Scenario = {
  locale: Locale;
  leftStatus: PanelStatus;
  leaderboardStatus: PanelStatus;
  streakCount: number;
  username: string;
  level: number;
  levelXp: number;
  levelXpTarget: number;
  resources: { star: number; coin: number };
  scope: LeaderboardScope;
  entries: LeaderboardEntry[];
  currentUser: LeaderboardEntry | null;
};

const scenarioArb: fc.Arbitrary<Scenario> = fc.record({
  locale: localeArb,
  leftStatus: statusArb,
  leaderboardStatus: statusArb,
  streakCount: fc.nat({ max: 20 }),
  username: safeTextArb,
  level: fc.nat({ max: 99 }),
  levelXp: fc.nat({ max: 9999 }),
  levelXpTarget: fc.nat({ max: 9999 }),
  resources: fc.record({
    star: fc.nat({ max: 99999 }),
    coin: fc.nat({ max: 99999 }),
  }),
  scope: scopeArb,
  entries: fc.array(entryArb(), { minLength: 0, maxLength: 8 }),
  currentUser: fc.option(entryArb(), { nil: null }),
});

function renderDashboard(scenario: Scenario) {
  // Seed the persisted locale so the provider settles on it after mount; the
  // toolbar switcher also receives the locale prop directly so both halves agree.
  window.localStorage.setItem(LANG_KEY, scenario.locale);

  const emptyEquipment: AvatarEquipment[] = [];

  const toolbar = <LanguageSwitcher locale={scenario.locale} onChange={() => {}} />;

  const left = (
    <>
      <MascotPanel />
      <StreakPanel
        streakCount={scenario.streakCount}
        weekdays={deriveWeekdays(weekdayLabels(scenario.locale), scenario.streakCount)}
        status={scenario.leftStatus}
      />
      <CharacterPanel
        username={scenario.username}
        avatarEquipment={emptyEquipment}
        level={scenario.level}
        levelXp={scenario.levelXp}
        levelXpTarget={scenario.levelXpTarget}
        resources={scenario.resources}
        status={scenario.leftStatus}
      />
    </>
  );

  const center = (
    <>
      <SkillCityPanel />
      <HintBar />
    </>
  );

  const right = (
    <LeaderboardPanel
      scope={scenario.scope}
      onScopeChange={() => {}}
      period="WEEKLY"
      onPeriodChange={() => {}}
      entries={scenario.entries}
      currentUser={scenario.currentUser}
      status={scenario.leaderboardStatus}
    />
  );

  return render(
    <LanguageProvider>
      <PixelDashboardShell toolbar={toolbar} left={left} center={center} right={right} />
    </LanguageProvider>,
  );
}

/** Collect the text content of every text node under `root`. */
function collectTextNodes(root: Node): string[] {
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
  const texts: string[] = [];
  let node = walker.nextNode();
  while (node) {
    const text = node.textContent;
    if (text !== null && text.length > 0) {
      texts.push(text);
    }
    node = walker.nextNode();
  }
  return texts;
}

afterEach(() => {
  cleanup();
  window.localStorage.clear();
});

describe("Property 9: no annotation leakage", () => {
  it("never renders a text node beginning with \"NOTE:\" for any locale, status, or data", () => {
    fc.assert(
      fc.property(scenarioArb, (scenario) => {
        const { container } = renderDashboard(scenario);

        try {
          const offending = collectTextNodes(container).filter((text) =>
            text.trimStart().startsWith(ANNOTATION_PREFIX),
          );
          expect(offending).toEqual([]);
        } finally {
          cleanup();
          window.localStorage.clear();
        }
      }),
      { numRuns: 10 },
    );
  });
});
