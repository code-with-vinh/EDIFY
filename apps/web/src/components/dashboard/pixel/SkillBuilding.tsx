"use client";

import Link from "next/link";
import Image from "next/image";
import { Lock } from "lucide-react";
import type { CSSProperties, ReactNode } from "react";

import type { SkillKey } from "./types";
import type { LearnerLevel } from "@/lib/personalization-api";

const SKILL_BUILDING_ASSET_SUFFIX: Record<SkillKey, string> = {
  NGHE: "Lis",
  NOI: "Spe",
  DOC: "Read",
  VIET: "Wri",
  VOCAB: "Vocab",
  GRAMMAR: "Gram",
};

const BOTTOM_TRANS_MAP: Record<string, { bottom: number; width: number }> = {
  "A1_Gram": { bottom: 432, width: 839 },
  "A1_Lis": { bottom: 389, width: 839 },
  "A1_Read": { bottom: 386, width: 839 },
  "A1_Spe": { bottom: 448, width: 839 },
  "A1_Vocab": { bottom: 386, width: 839 },
  "A1_Wri": { bottom: 386, width: 839 },

  "A2_Gram": { bottom: 194, width: 839 },
  "A2_Lis": { bottom: 235, width: 839 },
  "A2_Read": { bottom: 232, width: 839 },
  "A2_Spe": { bottom: 177, width: 839 },
  "A2_Vocab": { bottom: 202, width: 839 },
  "A2_Wri": { bottom: 199, width: 839 },

  "B1_Gram": { bottom: 50, width: 839 },
  "B1_Lis": { bottom: 75, width: 839 },
  "B1_Read": { bottom: 46, width: 839 },
  "B1_Spe": { bottom: 70, width: 839 },
  "B1_Vocab": { bottom: 26, width: 839 },
  "B1_Wri": { bottom: 39, width: 839 },

  "B2_Gram": { bottom: 41, width: 839 },
  "B2_Lis": { bottom: 24, width: 839 },
  "B2_Read": { bottom: 66, width: 839 },
  "B2_Spe": { bottom: 24, width: 839 },
  "B2_Vocab": { bottom: 14, width: 839 },
  "B2_Wri": { bottom: 24, width: 839 },

  "C1_Gram": { bottom: 6, width: 837 },
  "C1_Lis": { bottom: 0, width: 837 },
  "C1_Read": { bottom: 48, width: 837 },
  "C1_Spe": { bottom: 56, width: 837 },
  "C1_Vocab": { bottom: 38, width: 837 },
  "C1_Wri": { bottom: 32, width: 837 },

  "C2_Gram": { bottom: 39, width: 839 },
  "C2_Lis": { bottom: 39, width: 839 },
  "C2_Read": { bottom: 33, width: 839 },
  "C2_Spe": { bottom: 20, width: 839 },
  "C2_Vocab": { bottom: 21, width: 839 },
  "C2_Wri": { bottom: 8, width: 839 }
};

type SkillBuildingProps = {
  /**
   * Stable, language-independent skill identifier. Drives the icon/accent and
   * never changes with the active language (Requirement 6.4).
   */
  skill: SkillKey;
  /**
   * Locale-resolved display label, e.g. "NGHE"/"NÓI" (vi) or
   * "LISTENING"/"SPEAKING" (en). Resolved by the parent from the dictionary.
   */
  label: string;
  /** Skill icon, consistently sized within the skill-icon group (Req 11.4). */
  icon: ReactNode;
  /** Learning route this building navigates to when activated. */
  href?: string;
  /** Optional action for buildings that do not navigate yet. */
  onClick?: () => void;
  /**
   * When true, the building renders in a reduced-saturation locked state with a
   * lock indicator and is non-navigable (Requirement 6.7).
   */
  locked?: boolean;
  /** Per-building identity accent color (`docs/layout.md` §5.3). */
  accentColor: string;
  /** Temporary PNG mock used until final pixel-art building assets are ready. */
  imageSrc?: string;
  /** Current level to determine the bottom transparent margin for alignment. */
  level?: LearnerLevel;
  /** Label for fallback/mock placement state if level is undefined. */
  assessmentLabel?: string;
};

/**
 * A single clickable building in the skill city (Requirements 6.4–6.7).
 *
 * The whole building is the hit target. Unlocked buildings render as a
 * `next/link` anchor so `href` is the route and the browser navigation
 * convention applies; locked buildings render as a disabled `<button>` so they
 * are non-navigable while still being discoverable by assistive technology.
 *
 * Visual behaviour is driven by `pixel-dashboard.css`:
 * - per-building accent color exposed as the `--pixel-building-accent` custom
 *   property and applied to the building body,
 * - hover state + pointer cursor on pointer-capable devices (Req 6.5),
 * - a visible keyboard focus outline drawn *outside* the element so it is never
 *   clipped by the skill-city panel's overflow (Req 6.6),
 * - reduced-saturation + lock badge for the locked state (Req 6.7).
 *
 * The `skill` key and `href` are language-independent; only `label` is
 * locale-resolved (by the parent).
 */
export function SkillBuilding({
  skill,
  label,
  icon,
  href,
  onClick,
  locked = false,
  accentColor,
  imageSrc,
  level,
  assessmentLabel,
}: SkillBuildingProps) {
  const resolvedLevel = level ?? "A1";
  const suffix = SKILL_BUILDING_ASSET_SUFFIX[skill];
  const key = `${resolvedLevel}_${suffix}`;
  const transData = BOTTOM_TRANS_MAP[key] ?? { bottom: 0, width: 839 };
  const bottomRatio = transData.bottom / transData.width;

  // Expose the per-building accent color and bottom ratio to CSS without leaking
  // inline colors throughout the markup. CSS owns how they are applied.
  const accentStyle = {
    "--pixel-building-accent": accentColor,
    "--building-bottom-ratio": bottomRatio,
  } as CSSProperties;

  const inner = (
    <>
      <span className="pixel-building__body">
        {imageSrc ? (
          <>
            <Image
              className="pixel-building__image"
              src={imageSrc}
              alt=""
              aria-hidden="true"
              width={839}
              height={1875}
              unoptimized
            />
            <span className="pixel-building__icon pixel-building__icon--fallback" aria-hidden="true">
              {icon}
            </span>
          </>
        ) : (
          <span className="pixel-building__icon" aria-hidden="true">
            {icon}
          </span>
        )}
        {locked ? (
          <span className="pixel-building__lock" aria-hidden="true">
            <Lock size={16} strokeWidth={2.5} />
          </span>
        ) : null}
      </span>
      <span className="pixel-building__sign">
        <span className="pixel-building__label">{label}</span>
        <span className={`pixel-building__level${level ? " is-measured" : ""}`}>
          {level ?? assessmentLabel ?? "Not assessed"}
        </span>
      </span>
    </>
  );

  if (locked) {
    // Locked buildings are non-navigable. A disabled button keeps the whole
    // building as a single non-interactive hit target while remaining in the
    // accessibility tree with a descriptive name.
    return (
      <button
        type="button"
        className="pixel-building pixel-building--locked"
        data-skill={skill}
        style={accentStyle}
        disabled
        aria-disabled="true"
        aria-label={`${label} (locked)`}
      >
        {inner}
      </button>
    );
  }

  if (onClick) {
    return (
      <button
        type="button"
        className="pixel-building"
        data-skill={skill}
        style={accentStyle}
        onClick={onClick}
        aria-label={label}
      >
        {inner}
      </button>
    );
  }

  return (
    <Link
      href={href ?? "#"}
      className="pixel-building"
      data-skill={skill}
      style={accentStyle}
      aria-label={label}
    >
      {inner}
    </Link>
  );
}

export type { SkillBuildingProps };
