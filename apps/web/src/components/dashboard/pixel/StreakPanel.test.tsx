import { render, screen, within } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { LanguageProvider } from "./LanguageProvider";
import { StreakPanel } from "./StreakPanel";
import type { WeekdayState } from "./types";

/** Render the panel inside the language provider the component requires. */
function renderStreak(ui: React.ReactElement) {
  return render(<LanguageProvider>{ui}</LanguageProvider>);
}

const VI_LABELS = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"] as const;

/** Build a seven-entry weekday array, marking the first `completedCount` done. */
function buildWeekdays(completedCount: number): WeekdayState[] {
  return VI_LABELS.map((label, index) => ({
    label,
    completed: index < completedCount,
  }));
}

describe("StreakPanel", () => {
  it("renders '{n} DAYS' with the streak count (Req 4.2)", () => {
    renderStreak(
      <StreakPanel streakCount={5} weekdays={buildWeekdays(5)} status="ready" />,
    );

    expect(screen.getByText("5")).toBeInTheDocument();
    expect(screen.getByText("DAYS")).toBeInTheDocument();
  });

  it("renders seven weekday indicators in order with their labels (Req 4.3)", () => {
    renderStreak(
      <StreakPanel streakCount={3} weekdays={buildWeekdays(3)} status="ready" />,
    );

    const renderedLabels = screen
      .getAllByText(/^(T2|T3|T4|T5|T6|T7|CN)$/)
      .map((node) => node.textContent);

    expect(renderedLabels).toEqual([...VI_LABELS]);
  });

  it("renders check marks only on completed days (Req 4.4, 4.5)", () => {
    // First three days completed, remaining four not completed.
    renderStreak(
      <StreakPanel streakCount={3} weekdays={buildWeekdays(3)} status="ready" />,
    );

    const items = screen.getAllByRole("listitem");
    expect(items).toHaveLength(7);

    // Completed indicators expose a "✓" in their accessible label; the
    // not-completed ones expose only the bare weekday label.
    const completed = items.filter((item) =>
      within(item).queryByLabelText(/✓$/),
    );
    expect(completed).toHaveLength(3);

    // The completed ones are exactly the first three (T2, T3, T4).
    expect(within(items[0]).getByLabelText("T2 ✓")).toBeInTheDocument();
    expect(within(items[2]).getByLabelText("T4 ✓")).toBeInTheDocument();
    expect(within(items[3]).getByLabelText("T5")).toBeInTheDocument();
  });

  it("renders '0 DAYS' with all seven indicators not completed (Req 4.6)", () => {
    renderStreak(
      <StreakPanel streakCount={0} weekdays={buildWeekdays(0)} status="ready" />,
    );

    expect(screen.getByText("0")).toBeInTheDocument();
    expect(screen.getByText("DAYS")).toBeInTheDocument();

    const items = screen.getAllByRole("listitem");
    const completed = items.filter((item) =>
      within(item).queryByLabelText(/✓$/),
    );
    expect(completed).toHaveLength(0);
  });

  it("renders a skeleton on loading while preserving the panel frame (Req 10.2)", () => {
    renderStreak(
      <StreakPanel streakCount={5} weekdays={buildWeekdays(5)} status="loading" />,
    );

    // Frame is preserved: the panel (labelled by its title) is still present.
    expect(
      screen.getByRole("region", { name: "STUDY STREAK" }),
    ).toBeInTheDocument();
    // But the data content is not rendered while loading.
    expect(screen.queryByText("DAYS")).not.toBeInTheDocument();
  });

  it("renders an inline error while preserving the panel frame (Req 10.3)", () => {
    renderStreak(
      <StreakPanel streakCount={5} weekdays={buildWeekdays(5)} status="error" />,
    );

    expect(
      screen.getByRole("region", { name: "STUDY STREAK" }),
    ).toBeInTheDocument();
    expect(screen.getByRole("alert")).toBeInTheDocument();
    expect(screen.queryByText("DAYS")).not.toBeInTheDocument();
  });
});
