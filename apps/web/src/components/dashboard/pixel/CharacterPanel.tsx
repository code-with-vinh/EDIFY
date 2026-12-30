"use client";

import { Progress, Skeleton } from "antd";
import { Coins, Star } from "lucide-react";
import Link from "next/link";
import { BanhMiIcon } from "@/components/brand/BanhMiIcon";

import { LayeredAvatar } from "@/components/avatar/LayeredAvatar";
import type { AvatarEquipment } from "@/lib/avatar-api";

import { useI18n } from "./LanguageProvider";
import { PixelPanel } from "./PixelPanel";
import { PixelTitleRibbon } from "./PixelTitleRibbon";
import { computeXpFillPercent } from "./selectors";
import type { PanelStatus } from "./types";

type CharacterPanelProps = {
  /** Display name shown under the avatar. */
  username: string;
  /** Uploaded profile avatar URL; when present it takes priority in profile contexts. */
  avatarUrl?: string | null;
  /** Equipped avatar layers; an empty array falls back to the default avatar. */
  avatarEquipment: AvatarEquipment[];
  /** Current level, rendered as `Lv. {level}`. */
  level: number;
  /** XP accumulated within the current level. */
  levelXp: number;
  /** XP required to complete the current level. */
  levelXpTarget: number;
  /** Resource counters rendered in the points / Non La row. */
  resources: { star: number; coin: number };
  /** Loading lifecycle for the data-bound body. */
  status: PanelStatus;
};

/** Consistent icon size for the resource row (Req 11.4). */
const RESOURCE_ICON_SIZE = 18;

/** Avatar render size inside the panel body. */
const AVATAR_SIZE = 240;

/**
 * "NHÂN VẬT" character panel (Requirement 5).
 *
 * Shows the learner's avatar (via the shared {@link LayeredAvatar}, which
 * renders a default avatar when no equipment is supplied — Req 5.5), username,
 * current level, an XP progress bar filled proportionally to
 * `levelXp / levelXpTarget`, the XP text `"{levelXp}/{levelXpTarget}XP"`, and a
 * points / Non La resource row (Req 5.1–5.4).
 *
 * The outer {@link PixelPanel} frame and title ribbon are rendered for every
 * `status`; only the inner body swaps between a skeleton (`loading`), an inline
 * error (`error`), and the data view (`ready`), so the panel keeps a stable
 * position in the grid (Req 10.2, 10.3).
 */
export function CharacterPanel({
  username,
  avatarEquipment,
  level,
  levelXp,
  levelXpTarget,
  resources,
  status,
}: CharacterPanelProps) {
  const { t } = useI18n();

  return (
    <PixelPanel className="pixel-character-panel" ariaLabel={t("panel.character")}>
      <PixelTitleRibbon text={t("panel.character")} />
      <div className="pixel-character-panel__body">
        {status === "loading" ? (
          <CharacterPanelSkeleton />
        ) : status === "error" ? (
          <CharacterPanelError />
        ) : (
          <CharacterPanelContent
            username={username}
            avatarEquipment={avatarEquipment}
            level={level}
            levelXp={levelXp}
            levelXpTarget={levelXpTarget}
            resources={resources}
            levelLabel={t("char.level")}
            xpSuffix={t("char.xpSuffix")}
          />
        )}
      </div>
    </PixelPanel>
  );
}

type CharacterPanelContentProps = {
  username: string;
  avatarEquipment: AvatarEquipment[];
  level: number;
  levelXp: number;
  levelXpTarget: number;
  resources: { star: number; coin: number };
  levelLabel: string;
  xpSuffix: string;
};

function CharacterPanelContent({
  username,
  avatarEquipment,
  level,
  levelXp,
  levelXpTarget,
  resources,
  levelLabel,
  xpSuffix,
}: CharacterPanelContentProps) {
  // Proportional XP fill, guarded against a non-positive target (Req 5.4).
  const xpPercent = computeXpFillPercent(levelXp, levelXpTarget);
  // Exact XP text format required by Req 5.2: "{levelXp}/{levelXpTarget}XP".
  const xpText = `${levelXp}/${levelXpTarget}${xpSuffix}`;

  return (
    <div className="pixel-character-panel__content">
      <Link
        href="/avatar"
        className="pixel-character-panel__avatar"
        aria-label="Edit avatar character"
        title="Edit avatar"
      >
        <LayeredAvatar equipment={avatarEquipment} size={AVATAR_SIZE} />
      </Link>

      <p className="pixel-character-panel__username" title={username}>
        {username}
      </p>

      <p className="pixel-character-panel__level">{`${levelLabel} ${level}`}</p>

      <div className="pixel-character-panel__xp">
        <Progress
          className="pixel-character-panel__xp-bar"
          percent={xpPercent}
          showInfo={false}
          strokeColor="var(--pixel-accent-green)"
          railColor="var(--pixel-panel-bg-strong)"
          aria-label={xpText}
        />
        <span className="pixel-character-panel__xp-text">{xpText}</span>
      </div>

      <ul className="pixel-character-panel__resources" aria-label="Resources">
        <li className="pixel-character-panel__resource">
          <Star
            className="pixel-character-panel__resource-icon"
            size={RESOURCE_ICON_SIZE}
            aria-hidden
          />
          <span className="pixel-character-panel__resource-value">{resources.star}</span>
        </li>
        <li className="pixel-character-panel__resource">
          <BanhMiIcon
            className="pixel-character-panel__resource-icon"
            size={27}
          />
          <span className="pixel-character-panel__resource-value">{resources.coin}</span>
        </li>
      </ul>
    </div>
  );
}

/** Skeleton placeholder shown while character data loads (Req 10.2). */
function CharacterPanelSkeleton() {
  return (
    <div className="pixel-character-panel__content" aria-hidden>
      <div className="pixel-character-panel__avatar">
        <Skeleton.Avatar active size={AVATAR_SIZE} shape="square" />
      </div>
      <Skeleton active title={{ width: "60%" }} paragraph={{ rows: 2, width: ["80%", "100%"] }} />
    </div>
  );
}

/** Compact inline error shown when character data fails to load (Req 10.3). */
function CharacterPanelError() {
  return (
    <div className="pixel-character-panel__error" role="alert">
      <span>Không tải được thông tin nhân vật.</span>
    </div>
  );
}

export type { CharacterPanelProps };
