import type { AvatarEquipment } from "@/lib/avatar-api";
import type { LearnerLevel } from "@/lib/personalization-api";

/**
 * Shared types for the pixel-art dashboard layout.
 *
 * These are frontend-only presentation types. No new persisted models are
 * introduced; the view model adapts existing API responses
 * (`DashboardResponse` + profile) into panel-ready shapes.
 */

/**
 * Loading lifecycle for each data-bound panel. Panels keep a stable outer
 * frame across every status and only swap their inner content
 * (skeleton / error / data), so sibling panels never shift.
 */
export type PanelStatus = "loading" | "error" | "ready";

/**
 * Stable, language-independent identifier for each of the six skill
 * buildings. The key, order, and navigation route never change with the
 * active language; only the displayed label is locale-resolved.
 */
export type SkillKey = "NGHE" | "NOI" | "DOC" | "VIET" | "VOCAB" | "GRAMMAR";

/**
 * A single weekday indicator in the study-streak panel. `label` is the
 * locale-resolved display text (e.g. "T2".."CN" for Vietnamese or
 * "Mon".."Sun" for English); `completed` marks whether that day counts
 * toward the current streak.
 */
export type WeekdayState = {
  label: string;
  completed: boolean;
};

/**
 * Derived view model assembled in the dashboard page from
 * `DashboardResponse` + profile data. Centralizes the mapping so panel
 * props stay simple and the selectors remain testable in isolation.
 */
export type DashboardViewModel = {
  username: string;
  avatarUrl: string | null;
  avatarEquipment: AvatarEquipment[];
  /** ranking.currentStreak ?? 0 */
  streakCount: number;
  /** Derived from streakCount over the current week (length 7, order T2..CN). */
  weekdays: WeekdayState[];
  /** ranking.level */
  level: number;
  /** ranking.levelXp */
  levelXp: number;
  /** ranking.levelXpTarget */
  levelXpTarget: number;
  /** coin <- wallet.balance; star <- ranking.totalPoints. */
  resources: {
    star: number;
    coin: number;
  };
  skillLevels: Partial<Record<SkillKey, LearnerLevel>>;
};
