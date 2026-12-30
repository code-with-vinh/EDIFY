import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import type { LeaderboardEntry, LeaderboardScope } from "@/lib/ranking-api";

import { LanguageProvider } from "./LanguageProvider";
import { LeaderboardPanel } from "./LeaderboardPanel";

/** Render the panel inside the language provider the component requires. */
function renderPanel(ui: React.ReactElement) {
  return render(<LanguageProvider>{ui}</LanguageProvider>);
}

/** Build a single leaderboard entry with sensible defaults for the fields under test. */
function makeEntry(overrides: Partial<LeaderboardEntry> = {}): LeaderboardEntry {
  return {
    userId: `user-${overrides.rankPosition ?? "x"}`,
    displayName: "Learner",
    avatarUrl: null,
    level: null,
    rankPosition: null,
    points: 0,
    completedActivities: 0,
    activeDays: 0,
    streak: null,
    currentStudent: false,
    ...overrides,
  };
}

/** Six entries ordered so list position (index + 1) drives the rank indicator. */
function makeSixEntries(): LeaderboardEntry[] {
  return Array.from({ length: 6 }, (_, index) =>
    makeEntry({
      userId: `user-${index + 1}`,
      displayName: `Player ${index + 1}`,
      rankPosition: index + 1,
      points: (6 - index) * 100,
    }),
  );
}

const baseProps = {
  scope: "GLOBAL" as LeaderboardScope,
  onScopeChange: () => {},
  period: "WEEKLY" as const,
  onPeriodChange: () => {},
  entries: [] as LeaderboardEntry[],
  currentUser: null,
  status: "ready" as const,
};

describe("LeaderboardPanel", () => {
  it("renders a medal for ranks 1–3 and a numeric position for ranks 4–6 (Req 8.4)", () => {
    const { container } = renderPanel(
      <LeaderboardPanel {...baseProps} entries={makeSixEntries()} />,
    );

    const list = container.querySelector(".pixel-leaderboard__list");
    const rows = Array.from(
      list?.querySelectorAll<HTMLElement>(":scope > .pixel-leaderboard__row") ?? [],
    );
    expect(rows).toHaveLength(6);

    rows.forEach((row, index) => {
      const position = index + 1;
      const medal = row.querySelector(".pixel-leaderboard__rank--medal");
      const numeric = row.querySelector(".pixel-leaderboard__rank--number");

      if (position <= 3) {
        expect(medal).not.toBeNull();
        expect(medal?.getAttribute("aria-label")).toBe(`#${position}`);
        expect(numeric).toBeNull();
      } else {
        expect(medal).toBeNull();
        expect(numeric).not.toBeNull();
        expect(numeric?.textContent).toBe(String(position));
      }
    });
  });

  it("renders the ranked entries' usernames and XP (Req 8.3)", () => {
    renderPanel(<LeaderboardPanel {...baseProps} entries={makeSixEntries()} />);

    expect(screen.getByText("Player 1")).toBeInTheDocument();
    expect(screen.getByText("Player 6")).toBeInTheDocument();
    expect(screen.getByText("600 XP")).toBeInTheDocument();
  });

  it("calls onScopeChange('FRIENDS') when the learner picks the 'Bạn bè' option (Req 8.5)", async () => {
    const user = userEvent.setup();
    const onScopeChange = vi.fn();

    renderPanel(
      <LeaderboardPanel
        {...baseProps}
        entries={makeSixEntries()}
        onScopeChange={onScopeChange}
      />,
    );

    await user.click(screen.getByText("Bạn bè"));

    expect(onScopeChange).toHaveBeenCalledTimes(1);
    expect(onScopeChange).toHaveBeenCalledWith("FRIENDS");
  });

  it("renders the current-user row separately exactly once, even when ranked outside the top six (Req 8.6)", () => {
    const currentUser = makeEntry({
      userId: "current-user",
      displayName: "Me",
      rankPosition: 42,
      points: 10,
    });

    const { container } = renderPanel(
      <LeaderboardPanel
        {...baseProps}
        entries={makeSixEntries()}
        currentUser={currentUser}
      />,
    );

    // Exactly one highlighted self row.
    const selfRows = container.querySelectorAll(".pixel-leaderboard__row--self");
    expect(selfRows).toHaveLength(1);

    // The self row is never merged into the ranked list.
    const list = container.querySelector(".pixel-leaderboard__list");
    expect(list?.querySelector(".pixel-leaderboard__row--self")).toBeNull();

    // The current user's data is rendered.
    expect(screen.getByText("Me")).toBeInTheDocument();
    expect(screen.getByText("10 XP")).toBeInTheDocument();
  });

  it("renders the empty-state message while preserving the panel frame when there are no entries (Req 8.8)", () => {
    renderPanel(<LeaderboardPanel {...baseProps} entries={[]} />);

    // Panel frame (title ribbon) remains present.
    expect(screen.getByRole("region", { name: "BẢNG XẾP HẠNG" })).toBeInTheDocument();
    expect(screen.getByText("BẢNG XẾP HẠNG")).toBeInTheDocument();

    // Empty-state message is shown; no ranked list rendered.
    expect(screen.getByText("Chưa có dữ liệu xếp hạng.")).toBeInTheDocument();
    expect(
      document.querySelector(".pixel-leaderboard__list"),
    ).toBeNull();
  });

  it("renders the scope control with both labels (Req 8.2)", () => {
    renderPanel(<LeaderboardPanel {...baseProps} entries={makeSixEntries()} />);

    expect(screen.getByText("Toàn cầu")).toBeInTheDocument();
    expect(screen.getByText("Bạn bè")).toBeInTheDocument();
  });

  it("defaults to the weekly period option and calls onPeriodChange('DAILY') when the learner picks day", async () => {
    const user = userEvent.setup();
    const onPeriodChange = vi.fn();

    renderPanel(
      <LeaderboardPanel
        {...baseProps}
        entries={makeSixEntries()}
        onPeriodChange={onPeriodChange}
      />,
    );

    expect(screen.getByText("Tuần")).toBeInTheDocument();

    await user.click(screen.getByText("Ngày"));

    expect(onPeriodChange).toHaveBeenCalledTimes(1);
    expect(onPeriodChange).toHaveBeenCalledWith("DAILY");
  });

  it("opens an avatar preview popup when clicking another learner", async () => {
    const user = userEvent.setup();

    renderPanel(<LeaderboardPanel {...baseProps} entries={makeSixEntries()} />);

    await user.click(screen.getByRole("button", { name: "Xem nhân vật của Player 1" }));

    expect(screen.getByRole("dialog")).toBeInTheDocument();
    expect(screen.getAllByText("Player 1").length).toBeGreaterThan(0);
    expect(screen.getByText("#1")).toBeInTheDocument();
  });
});
