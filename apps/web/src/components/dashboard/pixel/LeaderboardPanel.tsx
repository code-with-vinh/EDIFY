"use client";

import { useState, type KeyboardEvent } from "react";

import { Avatar, Modal, Segmented, Skeleton } from "antd";

import { LayeredAvatar } from "@/components/avatar/LayeredAvatar";
import type { LeaderboardEntry, LeaderboardScope } from "@/lib/ranking-api";
import type { RankingPeriod } from "@/lib/ranking-api";

import { Crown, Trophy, Medal } from "lucide-react";
import { useI18n } from "./LanguageProvider";
import { PixelPanel } from "./PixelPanel";
import { PixelTitleRibbon } from "./PixelTitleRibbon";
import type { PanelStatus } from "./types";

type LeaderboardPanelProps = {
  /** Active leaderboard scope ("GLOBAL" | "FRIENDS"). */
  scope: LeaderboardScope;
  /** Called when the learner picks a different scope (Req 8.5). */
  onScopeChange: (scope: LeaderboardScope) => void;
  /** Active ranking period; dashboard defaults this to weekly. */
  period: RankingPeriod;
  /** Called when the learner switches between weekly and daily rankings. */
  onPeriodChange: (period: RankingPeriod) => void;
  /** Ranked entries for the active scope; only the top six are rendered (Req 8.3). */
  entries: LeaderboardEntry[];
  /** The signed-in user's entry, rendered as a separate highlighted row (Req 8.6). */
  currentUser: LeaderboardEntry | null;
  /** Loading lifecycle for the data-bound body. */
  status: PanelStatus;
};

/** Maximum number of ranked rows shown in the panel (Req 8.3). */
const MAX_RANKED_ROWS = 6;

/** Highest rank position that earns a medal indicator instead of a number (Req 8.4). */
const MEDAL_RANK_LIMIT = 3;

/** Medal palette for ranks 1, 2, and 3 (gold / silver / bronze). */
const MEDAL_COLORS: Record<number, string> = {
  1: "#f2b705",
  2: "#c0c0c0",
  3: "#cd7f32",
};

/**
 * "BẢNG XẾP HẠNG" leaderboard panel (Requirement 8).
 *
 * Renders a scope control ("Toàn cầu" / "Bạn bè"), up to six ranked rows with a
 * medal indicator for positions 1–3 and a numeric position for 4–6 (Req 8.3,
 * 8.4), and a separately-rendered highlighted current-user row that appears
 * exactly once even when the user is outside the top six (Req 8.6). Usernames
 * that overflow their row are ellipsis-truncated at a constant row height
 * (Req 8.7). When the active scope returns no entries an empty-state message is
 * shown while the panel frame is preserved (Req 8.8).
 *
 * The outer {@link PixelPanel} frame and title ribbon render for every
 * {@link PanelStatus}; only the inner body swaps between a skeleton
 * (`loading`), an inline error (`error`), and the data view (`ready`), so the
 * panel keeps a stable position in the grid (Req 10.2, 10.3).
 */
export function LeaderboardPanel({
  scope,
  onScopeChange,
  period,
  onPeriodChange,
  entries,
  currentUser,
  status,
}: LeaderboardPanelProps) {
  const { t } = useI18n();
  const title = t("panel.leaderboard");

  return (
    <PixelPanel className="pixel-leaderboard" ariaLabel={title}>
      <div className="pixel-leaderboard__header">
        <PixelTitleRibbon text={title} align="center" />
        <PeriodControl period={period} onPeriodChange={onPeriodChange} t={t} />
      </div>
      <div className="pixel-leaderboard__body">
        <ScopeControl scope={scope} onScopeChange={onScopeChange} t={t} />
        {status === "loading" ? (
          <LeaderboardSkeleton />
        ) : status === "error" ? (
          <LeaderboardError />
        ) : (
          <LeaderboardContent entries={entries} currentUser={currentUser} emptyText={t("leaderboard.empty")} />
        )}
      </div>
    </PixelPanel>
  );
}

type PeriodControlProps = {
  period: RankingPeriod;
  onPeriodChange: (period: RankingPeriod) => void;
  t: (key: string) => string;
};

function PeriodControl({ period, onPeriodChange, t }: PeriodControlProps) {
  return (
    <Segmented<RankingPeriod>
      className="pixel-leaderboard__period"
      size="small"
      value={period}
      onChange={(value) => onPeriodChange(value)}
      options={[
        { label: t("period.weekly"), value: "WEEKLY" },
        { label: t("period.daily"), value: "DAILY" },
      ]}
      aria-label={t("leaderboard.periodSwitch")}
    />
  );
}

type ScopeControlProps = {
  scope: LeaderboardScope;
  onScopeChange: (scope: LeaderboardScope) => void;
  t: (key: string) => string;
};

/**
 * Segmented scope switch. Selecting an option calls `onScopeChange` with the
 * stable `LeaderboardScope` value, which drives a re-render for that scope
 * (Req 8.2, 8.5). Display labels are locale-resolved; the underlying values
 * stay language-independent.
 */
function ScopeControl({ scope, onScopeChange, t }: ScopeControlProps) {
  return (
    <Segmented<LeaderboardScope>
      className="pixel-leaderboard__scope"
      block
      value={scope}
      onChange={(value) => onScopeChange(value)}
      options={[
        { label: t("scope.global"), value: "GLOBAL" },
        { label: t("scope.friends"), value: "FRIENDS" },
      ]}
    />
  );
}

type LeaderboardContentProps = {
  entries: LeaderboardEntry[];
  currentUser: LeaderboardEntry | null;
  emptyText: string;
};

function LeaderboardContent({ entries, currentUser, emptyText }: LeaderboardContentProps) {
  const [previewEntry, setPreviewEntry] = useState<LeaderboardEntry | null>(null);
  // Only the top six ranked entries are rendered (Req 8.3).
  const rankedEntries = entries.slice(0, MAX_RANKED_ROWS);

  // The backend returns the signed-in user both inside `entries` (when they are
  // in the visible ranks) and as the separate `currentStudent` row. To avoid
  // showing the same person twice, detect whether the current user is already
  // in the ranked list (matched by stable userId) and only render the separate
  // highlighted row when they are NOT (i.e. their rank is outside the top six).
  const isCurrentUserEntry = (entry: LeaderboardEntry) =>
    currentUser != null && entry.userId === currentUser.userId;
  const currentUserInRanked =
    currentUser != null && rankedEntries.some(isCurrentUserEntry);

  return (
    <div className="pixel-leaderboard__content">
      {rankedEntries.length > 0 ? (
        <ol className="pixel-leaderboard__list">
          {rankedEntries.map((entry, index) => (
            <LeaderboardRow
              key={`${entry.userId}-${entry.rankPosition ?? index}`}
              entry={entry}
              position={index + 1}
              isCurrentUser={isCurrentUserEntry(entry)}
              onPreview={isCurrentUserEntry(entry) ? undefined : setPreviewEntry}
            />
          ))}
        </ol>
      ) : (
        // Empty state keeps the panel frame intact (Req 8.8).
        <p className="pixel-leaderboard__empty" role="status">
          {emptyText}
        </p>
      )}

      {/*
        Render the separate, highlighted current-user row only when the user is
        not already shown in the ranked list above — i.e. when their rank falls
        outside the top six (Req 8.6). When they are in the top six their own
        row is highlighted in place instead, so they never appear twice.
      */}
      {currentUser && !currentUserInRanked ? (
        <LeaderboardRow entry={currentUser} position={currentUser.rankPosition} isCurrentUser />
      ) : null}

      <AvatarPreviewModal entry={previewEntry} onClose={() => setPreviewEntry(null)} />
    </div>
  );
}

type LeaderboardRowProps = {
  entry: LeaderboardEntry;
  /** Rank position used to choose a medal vs. numeric indicator. */
  position: number | null;
  /** Renders the highlighted current-user treatment when true (Req 8.6). */
  isCurrentUser?: boolean;
  /** Opens the avatar preview popup for another learner. */
  onPreview?: (entry: LeaderboardEntry) => void;
};

/**
 * A single leaderboard row: rank indicator, avatar, ellipsis-truncated
 * username, and right-aligned XP. The row height is fixed in CSS so it stays
 * constant regardless of username length (Req 8.7).
 */
function LeaderboardRow({ entry, position, isCurrentUser = false, onPreview }: LeaderboardRowProps) {
  const className = isCurrentUser
    ? "pixel-leaderboard__row pixel-leaderboard__row--self"
    : "pixel-leaderboard__row";
  const isPreviewable = Boolean(onPreview);

  function handleKeyDown(event: KeyboardEvent<HTMLLIElement>) {
    if (!isPreviewable) {
      return;
    }

    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      onPreview?.(entry);
    }
  }

  return (
    <li
      className={isPreviewable ? `${className} pixel-leaderboard__row--previewable` : className}
      role={isPreviewable ? "button" : undefined}
      tabIndex={isPreviewable ? 0 : undefined}
      aria-label={isPreviewable ? `Xem nhân vật của ${entry.displayName}` : undefined}
      onClick={isPreviewable ? () => onPreview?.(entry) : undefined}
      onKeyDown={handleKeyDown}
    >
      <RankIndicator position={position} />
      <Avatar
        className="pixel-leaderboard__avatar"
        src={entry.avatarUrl ?? undefined}
        size={32}
        alt={entry.displayName}
      >
        {entry.displayName.charAt(0).toUpperCase()}
      </Avatar>
      <span className="pixel-leaderboard__name" title={entry.displayName}>
        {entry.displayName}
      </span>
      <span className="pixel-leaderboard__xp">{`${entry.points} XP`}</span>
    </li>
  );
}

type AvatarPreviewModalProps = {
  entry: LeaderboardEntry | null;
  onClose: () => void;
};

function AvatarPreviewModal({ entry, onClose }: AvatarPreviewModalProps) {
  const equipment = entry?.avatarEquipment ?? [];

  return (
    <Modal
      className="pixel-leaderboard-avatar-modal"
      open={entry !== null}
      onCancel={onClose}
      footer={null}
      centered
      getContainer={false}
      title={entry?.displayName ?? ""}
    >
      {entry ? (
        <div className="pixel-leaderboard-avatar-modal__content">
          <LayeredAvatar equipment={equipment} size={260} />
          <div className="pixel-leaderboard-avatar-modal__meta">
            <span>{entry.rankPosition ? `#${entry.rankPosition}` : "Chưa xếp hạng"}</span>
            <span>{`${entry.points} XP`}</span>
          </div>
        </div>
      ) : null}
    </Modal>
  );
}

type RankIndicatorProps = {
  position: number | null;
};

/**
 * Renders a medal for rank positions 1–3 and a numeric position for 4–6
 * (Req 8.4). When no rank position is known a neutral dash is shown so the
 * row layout stays aligned.
 */
function RankIndicator({ position }: RankIndicatorProps) {
  if (position !== null && position >= 1 && position <= MEDAL_RANK_LIMIT) {
    const color = MEDAL_COLORS[position] || "#f2b705";
    return (
      <span className="pixel-leaderboard__rank pixel-leaderboard__rank--medal" aria-label={`#${position}`}>
        {position === 1 ? (
          <Crown size={20} color={color} fill={`${color}22`} strokeWidth={2.5} />
        ) : position === 2 ? (
          <Trophy size={18} color={color} fill={`${color}22`} strokeWidth={2.5} />
        ) : (
          <Medal size={18} color={color} fill={`${color}22`} strokeWidth={2.5} />
        )}
      </span>
    );
  }

  return (
    <span className="pixel-leaderboard__rank pixel-leaderboard__rank--number">
      {position !== null ? position : "–"}
    </span>
  );
}

/** Loading placeholder that preserves the panel frame (Req 10.2). */
function LeaderboardSkeleton() {
  return (
    <div className="pixel-leaderboard__skeleton" aria-hidden="true">
      {Array.from({ length: MAX_RANKED_ROWS }).map((_, index) => (
        <div className="pixel-leaderboard__skeleton-row" key={index}>
          <Skeleton.Avatar active shape="circle" size="small" />
          <Skeleton.Input active size="small" block />
        </div>
      ))}
    </div>
  );
}

/** Inline error state that preserves the panel frame (Req 10.3). */
function LeaderboardError() {
  return (
    <div className="pixel-leaderboard__error" role="alert">
      <span>Không tải được bảng xếp hạng.</span>
    </div>
  );
}

export type { LeaderboardPanelProps };
