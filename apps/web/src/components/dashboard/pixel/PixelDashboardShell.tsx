"use client";

import type { ReactNode } from "react";

import "./pixel-dashboard.css";

/**
 * Props for {@link PixelDashboardShell}.
 *
 * The shell is a pure layout primitive: it is **slot-driven** and owns no data.
 * It is designed to render *inside* the shared application chrome
 * (`AppShell`), so it does NOT render its own header — the app-wide header
 * (navigation, dropdowns, account actions) is provided by `AppShell` so the
 * dashboard matches every other page. The page composes each panel (wiring
 * data, status, and handlers) and passes the already-rendered nodes in, which
 * keeps the shell presentational and lets the page remain the single source of
 * truth for data flow.
 */
export type PixelDashboardShellProps = {
  /**
   * Optional compact toolbar rendered above the three columns (e.g. the
   * language switcher). Kept out of the shared header so the header stays
   * identical to the rest of the app.
   */
  toolbar?: ReactNode;
  /** Left_Column content (Mascot / Streak / Character panels). */
  left: ReactNode;
  /** Center_Column content (Skill_City_Panel + Hint_Bar). */
  center: ReactNode;
  /** Right_Column content (Leaderboard_Panel). */
  right: ReactNode;
};

/**
 * Layout shell for the pixel dashboard (Requirement 1), rendered inside the
 * shared {@link AppShell} chrome.
 *
 * Renders an optional {@link toolbar} above a CSS Grid of three columns —
 * Left / Center / Right in left-to-right order (Req 1.1). At Viewport_Width ≥
 * 1280px the grid allocates the columns at 21.5% / 55.5% / 21.5% (within the
 * required 21–22% / 55–56% / 21–22% bands — Req 1.2) and aligns all three
 * column content tops to the same vertical position (Req 1.3).
 *
 * The dashboard region is fixed-height on desktop (it fills the viewport below
 * the shared header), with each column scrolling its own overflow internally.
 * Below 1280px it switches to a responsive two-column/tablet and one-column
 * mobile layout so primary content stays inside the viewport.
 *
 * Everything is wrapped in the `.pixel-dashboard` scope class so the dashboard
 * tokens apply. The shell renders no text of its own — in particular no
 * designer `NOTE:` annotations leak into the UI (Req 11.3).
 */
export function PixelDashboardShell({ toolbar, left, center, right }: PixelDashboardShellProps) {
  return (
    <div className="pixel-dashboard pixel-dashboard-root">
      {toolbar ? <div className="pixel-dashboard-toolbar">{toolbar}</div> : null}

      <div className="pixel-dashboard-shell__scroll">
        <section className="pixel-dashboard-shell" aria-label="Dashboard">
          <div className="pixel-dashboard-shell__col pixel-dashboard-shell__col--left">
            {left}
          </div>
          <div className="pixel-dashboard-shell__col pixel-dashboard-shell__col--center">
            {center}
          </div>
          <div className="pixel-dashboard-shell__col pixel-dashboard-shell__col--right">
            {right}
          </div>
        </section>
      </div>
    </div>
  );
}
