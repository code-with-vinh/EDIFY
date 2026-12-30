"use client";

import { Skeleton } from "antd";
import { Check, Flame } from "lucide-react";

import { PixelPanel } from "./PixelPanel";
import { PixelTitleRibbon } from "./PixelTitleRibbon";
import { useI18n } from "./LanguageProvider";
import type { PanelStatus, WeekdayState } from "./types";

type StreakPanelProps = {
  /** Current streak count; rendered as `{count} DAYS`. */
  streakCount: number;
  /**
   * Seven weekday indicators in render order (T2..CN for Vietnamese,
   * Mon..Sun for English). Derived by the parent via `selectors.ts`.
   */
  weekdays: WeekdayState[];
  /** Loading lifecycle for the panel. */
  status: PanelStatus;
};

/**
 * Study-streak panel (Requirement 4).
 *
 * Shows the title "STUDY STREAK", the current streak count formatted as
 * `{count} DAYS`, and seven locale-aware weekday indicators in order. A
 * completed day renders a brick-red filled circle with a white check mark; a
 * not-completed day renders an outlined circle without a check (Req 4.4, 4.5).
 * A zero streak ⇒ "0 DAYS" with all seven indicators not-completed (Req 4.6).
 *
 * The component is presentational: weekday completion (including the
 * zero-streak case) is derived upstream by `selectors.deriveWeekdays` and
 * passed in via `weekdays`. The title and the "DAYS" label are resolved from
 * the active-locale dictionary; the weekday labels arrive already localized in
 * each {@link WeekdayState}.
 *
 * Across every {@link PanelStatus} the outer frame (panel position and size)
 * is identical — only the inner content swaps between a skeleton, an inline
 * error, and the data view — so sibling panels never shift (Req 10.2, 10.3).
 */
export function StreakPanel({ streakCount, weekdays, status }: StreakPanelProps) {
  const { t } = useI18n();
  const title = t("panel.streak");

  return (
    <PixelPanel className="pixel-streak" ariaLabel={title}>
      <PixelTitleRibbon text={title} align="center" />
      <div className="pixel-streak__body">
        {status === "loading" ? (
          <StreakSkeleton />
        ) : status === "error" ? (
          <StreakError />
        ) : (
          <StreakContent
            streakCount={streakCount}
            weekdays={weekdays}
            daysLabel={t("streak.days")}
          />
        )}
      </div>
    </PixelPanel>
  );
}

type StreakContentProps = {
  streakCount: number;
  weekdays: WeekdayState[];
  daysLabel: string;
};

function StreakContent({ streakCount, weekdays, daysLabel }: StreakContentProps) {
  return (
    <>
      <div className="pixel-streak__count">
        <Flame className="pixel-streak__flame" aria-hidden="true" size={28} />
        <span className="pixel-streak__count-value">{streakCount}</span>
        <span className="pixel-streak__count-label">{daysLabel}</span>
      </div>
      <ul className="pixel-streak__week" role="list">
        {weekdays.map((day, index) => (
          <li
            key={`${day.label}-${index}`}
            className="pixel-streak__day"
            role="listitem"
          >
            <span
              className={
                day.completed
                  ? "pixel-streak__indicator pixel-streak__indicator--done"
                  : "pixel-streak__indicator"
              }
              aria-label={day.completed ? `${day.label} ✓` : day.label}
            >
              {day.completed ? (
                <Check
                  className="pixel-streak__check"
                  aria-hidden="true"
                  size={16}
                  strokeWidth={3}
                />
              ) : null}
            </span>
            <span className="pixel-streak__day-label">{day.label}</span>
          </li>
        ))}
      </ul>
    </>
  );
}

/** Loading placeholder that preserves the panel frame (Req 10.2). */
function StreakSkeleton() {
  return (
    <div className="pixel-streak__skeleton" aria-hidden="true">
      <Skeleton.Input active size="large" block />
      <div className="pixel-streak__week pixel-streak__week--skeleton">
        {Array.from({ length: 7 }).map((_, index) => (
          <Skeleton.Avatar key={index} active shape="circle" size="small" />
        ))}
      </div>
    </div>
  );
}

/** Inline error state that preserves the panel frame (Req 10.3). */
function StreakError() {
  return (
    <div className="pixel-streak__error" role="alert">
      <Flame className="pixel-streak__flame pixel-streak__flame--muted" aria-hidden="true" size={24} />
      <span>Không tải được chuỗi ngày học.</span>
    </div>
  );
}

export type { StreakPanelProps };
