import { cleanup, render, within } from "@testing-library/react";
import fc from "fast-check";
import { describe, expect, it } from "vitest";

import type { AvatarEquipment } from "@/lib/avatar-api";
import type { LeaderboardEntry, LeaderboardScope } from "@/lib/ranking-api";

import { CharacterPanel } from "./CharacterPanel";
import { LanguageProvider } from "./LanguageProvider";
import { LeaderboardPanel } from "./LeaderboardPanel";
import { StreakPanel } from "./StreakPanel";
import { deriveWeekdays } from "./selectors";
import type { PanelStatus } from "./types";

/** Vietnamese weekday labels in render order (T2..CN); only used to build valid props. */
const VI_WEEKDAY_LABELS = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"] as const;

/**
 * Property 7: Frame stability across states.
 *
 * For each data-bound panel and any status in {loading, error, ready}, the
 * panel's outer frame is present and identical — only the inner content
 * (skeleton / error / data) changes. jsdom has no layout, so the frame is
 * asserted structurally: the labelled `region` (with the panel's title as its
 * accessible name) and the title ribbon text are present in every status,
 * while the inner content is the only thing that swaps.
 *
 * **Validates: Requirements 10.2, 10.3**
 */

/** All panel statuses, generated uniformly. */
const statusArb = fc.constantFrom<PanelStatus>("loading", "error", "ready");

/** Default-locale (vi) panel titles used as the region accessible name + ribbon text. */
const STREAK_TITLE = "STUDY STREAK";
const CHARACTER_TITLE = "NHÂN VẬT";
const LEADERBOARD_TITLE = "BẢNG XẾP HẠNG";

/** Render a panel inside the LanguageProvider it depends on. */
function renderInProvider(node: React.ReactNode) {
  return render(<LanguageProvider>{node}</LanguageProvider>);
}

/**
 * Assert the outer frame is present for a panel: a labelled region with the
 * expected accessible name and a title ribbon showing that same text. These
 * must hold for every status (Req 10.2, 10.3).
 */
function expectFrame(container: HTMLElement, title: string) {
  const region = container.querySelector<HTMLElement>(`[role="region"][aria-label="${title}"]`);
  expect(region).not.toBeNull();

  const ribbon = container.querySelector(".pixel-title-ribbon__text");
  expect(ribbon).not.toBeNull();
  expect(ribbon?.textContent).toBe(title);
}

/**
 * Assert the inner content matches the status: a skeleton for `loading`, a
 * `role="alert"` for `error`, and the data content for `ready`. The data
 * marker is panel-specific (passed via `dataSelector`).
 */
function expectInnerForStatus(
  container: HTMLElement,
  status: PanelStatus,
  dataSelector: string,
) {
  const region = container.querySelector<HTMLElement>(`[role="region"]`)!;
  const scoped = within(region);

  if (status === "loading") {
    // Ant Design skeletons render an `.ant-skeleton` element.
    expect(region.querySelector(".ant-skeleton")).not.toBeNull();
  } else if (status === "error") {
    expect(scoped.queryByRole("alert")).not.toBeNull();
  } else {
    expect(region.querySelector(dataSelector)).not.toBeNull();
  }
}

// --- Arbitraries for valid panel props -------------------------------------

const avatarEquipmentArb: fc.Arbitrary<AvatarEquipment[]> = fc.constant([]);

const characterPropsArb = fc.record({
  username: fc.string({ minLength: 1, maxLength: 24 }),
  avatarEquipment: avatarEquipmentArb,
  level: fc.nat({ max: 999 }),
  levelXp: fc.nat({ max: 100_000 }),
  levelXpTarget: fc.integer({ min: 0, max: 100_000 }),
  resources: fc.record({
    star: fc.nat({ max: 100_000 }),
    coin: fc.nat({ max: 100_000 }),
  }),
});

const streakPropsArb = fc.record({
  streakCount: fc.nat({ max: 1_000 }),
});

const leaderboardEntryArb: fc.Arbitrary<LeaderboardEntry> = fc.record({
  userId: fc.string({ minLength: 1, maxLength: 8 }),
  displayName: fc.string({ minLength: 1, maxLength: 24 }),
  avatarUrl: fc.option(fc.webUrl(), { nil: null }),
  level: fc.option(fc.string({ maxLength: 4 }), { nil: null }),
  rankPosition: fc.option(fc.integer({ min: 1, max: 1_000 }), { nil: null }),
  points: fc.nat({ max: 100_000 }),
  completedActivities: fc.nat({ max: 1_000 }),
  activeDays: fc.nat({ max: 365 }),
  streak: fc.option(fc.nat({ max: 365 }), { nil: null }),
  currentStudent: fc.boolean(),
});

const leaderboardPropsArb = fc.record({
  scope: fc.constantFrom<LeaderboardScope>("GLOBAL", "FRIENDS"),
  entries: fc.array(leaderboardEntryArb, { minLength: 0, maxLength: 10 }),
  currentUser: fc.option(leaderboardEntryArb, { nil: null }),
});

// --- Property tests ---------------------------------------------------------

describe("Property 7: frame stability across states", () => {
  it("StreakPanel keeps an identical outer frame across loading/error/ready", () => {
    fc.assert(
      fc.property(statusArb, streakPropsArb, (status, props) => {
        const weekdays = deriveWeekdays(VI_WEEKDAY_LABELS, props.streakCount);
        const { container } = renderInProvider(
          <StreakPanel streakCount={props.streakCount} weekdays={weekdays} status={status} />,
        );

        try {
          expectFrame(container, STREAK_TITLE);
          expectInnerForStatus(container, status, ".pixel-streak__count");
        } finally {
          cleanup();
        }
      }),
      { numRuns: 30 },
    );
  });

  it("CharacterPanel keeps an identical outer frame across loading/error/ready", () => {
    fc.assert(
      fc.property(statusArb, characterPropsArb, (status, props) => {
        const { container } = renderInProvider(
          <CharacterPanel
            username={props.username}
            avatarEquipment={props.avatarEquipment}
            level={props.level}
            levelXp={props.levelXp}
            levelXpTarget={props.levelXpTarget}
            resources={props.resources}
            status={status}
          />,
        );

        try {
          expectFrame(container, CHARACTER_TITLE);
          expectInnerForStatus(container, status, ".pixel-character-panel__content");
        } finally {
          cleanup();
        }
      }),
      { numRuns: 30 },
    );
  });

  it("LeaderboardPanel keeps an identical outer frame across loading/error/ready", () => {
    fc.assert(
      fc.property(statusArb, leaderboardPropsArb, (status, props) => {
        const { container } = renderInProvider(
          <LeaderboardPanel
            scope={props.scope}
            onScopeChange={() => {}}
            period="WEEKLY"
            onPeriodChange={() => {}}
            entries={props.entries}
            currentUser={props.currentUser}
            status={status}
          />,
        );

        try {
          expectFrame(container, LEADERBOARD_TITLE);
          expectInnerForStatus(container, status, ".pixel-leaderboard__content");
        } finally {
          cleanup();
        }
      }),
      { numRuns: 30 },
    );
  });
});
