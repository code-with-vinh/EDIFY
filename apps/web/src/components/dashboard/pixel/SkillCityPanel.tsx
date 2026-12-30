"use client";

import {
  BookOpen,
  GraduationCap,
  Headphones,
  MessageCircle,
  Pencil,
  SquareStack,
} from "lucide-react";
import { message } from "antd";
import type { ReactNode } from "react";

import { PixelPanel } from "./PixelPanel";
import { PixelTitleRibbon } from "./PixelTitleRibbon";
import { SkillBuilding } from "./SkillBuilding";
import { useI18n } from "./LanguageProvider";
import type { SkillKey } from "./types";
import type { LearnerLevel } from "@/lib/personalization-api";

/**
 * Stable, language-independent descriptor for one skill building.
 *
 * `skill` (key), `href` (route) and the visual identity (`icon`, `accentColor`)
 * never change with the active language — only the displayed label is
 * locale-resolved by {@link SkillCityPanel} (Requirements 6.2–6.4, Property 4).
 */
type SkillBuildingDescriptor = {
  skill: SkillKey;
  href?: string;
  comingSoon?: boolean;
  icon: ReactNode;
  accentColor: string;
};

const DEFAULT_BUILDING_LEVEL: LearnerLevel = "A1";

const SKILL_BUILDING_ASSET_SUFFIX: Record<SkillKey, string> = {
  NGHE: "Lis",
  NOI: "Spe",
  DOC: "Read",
  VIET: "Wri",
  VOCAB: "Vocab",
  GRAMMAR: "Gram",
};

function getSkillBuildingImageSrc(skill: SkillKey, level?: LearnerLevel) {
  return `/pixel-city/${level ?? DEFAULT_BUILDING_LEVEL}_${SKILL_BUILDING_ASSET_SUFFIX[skill]}.png`;
}

/**
 * Consistent icon size for every skill building so the skill-icon group reads
 * as a single, evenly-sized set (Requirement 11.4). The shared
 * `pixel-building__icon` container also constrains the rendered SVG, but a
 * matching `size` keeps the source intent explicit.
 */
const SKILL_ICON_SIZE = 28;

/**
 * The single source-of-truth table for the six skill buildings.
 *
 * Order is fixed left-to-right (NGHE → NÓI → ĐỌC → VIẾT → VOCAB → GRAMMAR) and
 * is language-independent (Req 6.2, 6.3, Property 4). Each entry carries a
 * distinct skill icon and a per-building accent color.
 *
 * Route mapping (verified against `apps/web/src/app`):
 * - NGHE     → `/listening`   (dedicated route exists)
 * - NOI      → development notice until a dedicated speaking route exists
 * - DOC      → `/reading`     (dedicated route exists)
 * - VIET     → development notice until a dedicated writing route exists
 * - VOCAB    → `/vocabulary`  (dedicated route exists)
 * - GRAMMAR  → `/grammar`     (dedicated route exists)
 *
 * As dedicated speaking and writing routes land, update this table only.
 */
const SKILL_BUILDINGS: readonly SkillBuildingDescriptor[] = [
  {
    skill: "NGHE",
    href: "/listening",
    icon: <Headphones size={SKILL_ICON_SIZE} aria-hidden="true" />,
    accentColor: "var(--brand-exocarp)",
  },
  {
    skill: "NOI",
    comingSoon: true,
    icon: <MessageCircle size={SKILL_ICON_SIZE} aria-hidden="true" />,
    accentColor: "var(--brand-unripe)",
  },
  {
    skill: "DOC",
    href: "/reading",
    icon: <BookOpen size={SKILL_ICON_SIZE} aria-hidden="true" />,
    accentColor: "var(--brand-kumquat)",
  },
  {
    skill: "VIET",
    comingSoon: true,
    icon: <Pencil size={SKILL_ICON_SIZE} aria-hidden="true" />,
    accentColor: "var(--brand-cantaloupe)",
  },
  {
    skill: "VOCAB",
    href: "/vocabulary",
    icon: <SquareStack size={SKILL_ICON_SIZE} aria-hidden="true" />,
    accentColor: "var(--brand-orange-zest)",
  },
  {
    skill: "GRAMMAR",
    href: "/grammar",
    icon: <GraduationCap size={SKILL_ICON_SIZE} aria-hidden="true" />,
    accentColor: "var(--tag-orange-text)",
  },
] as const;

/**
 * The pixel-art "skill city" (Requirement 6).
 *
 * Renders the brick-red title ribbon "PHỐ KỸ NĂNG TIẾNG ANH" and the
 * description "Khám phá các tòa nhà kỹ năng và nâng cấp mỗi ngày!" (both
 * locale-resolved from the dictionary — Req 6.1), then exactly six
 * {@link SkillBuilding}s on a shared baseline in the fixed left-to-right order
 * NGHE → NÓI → ĐỌC → VIẾT → VOCAB → GRAMMAR (Req 6.2, 6.3, Property 4).
 *
 * Each building's stable `skill` key, route and visual identity come from the
 * {@link SKILL_BUILDINGS} table; only the displayed `label` is resolved from
 * the active locale (`skill.*` keys), so the key/order/route never change with
 * language. Buildings sit in a pixel sky scene that is the largest panel by
 * area (Req 1.4) — the panel is set to fill the center column via CSS.
 *
 * Non-essential decorative motion is disabled when `prefers-reduced-motion` is
 * requested; that gating lives in `pixel-dashboard.css` (Req 6.8, 6.9).
 */
export function SkillCityPanel({ skillLevels = {} }: { skillLevels?: Partial<Record<SkillKey, LearnerLevel>> }) {
  const { t } = useI18n();
  const [messageApi, contextHolder] = message.useMessage();
  const title = t("panel.skillCity");
  const description = t("skillCity.description");

  return (
    <>
      {contextHolder}
      <PixelPanel className="pixel-skill-city" ariaLabel={title}>
        <PixelTitleRibbon text={title} align="center" />
        <div className="pixel-skill-city__body">
          <p className="pixel-skill-city__description">{description}</p>
          <div className="pixel-skill-city__scene">
            <ul className="pixel-skill-city__buildings" role="list">
              {SKILL_BUILDINGS.map((building) => {
                const rawLevel = skillLevels[building.skill];
                const imageLevel = rawLevel ?? "A1";
                return (
                  <li key={building.skill} className="pixel-skill-city__building">
                    <SkillBuilding
                      skill={building.skill}
                      label={t(`skill.${building.skill}`)}
                      icon={building.icon}
                      href={building.href}
                      onClick={
                        building.comingSoon
                          ? () => void messageApi.info("Tính năng đang phát triển.")
                          : undefined
                      }
                      accentColor={building.accentColor}
                      imageSrc={getSkillBuildingImageSrc(building.skill, imageLevel)}
                      level={rawLevel}
                      assessmentLabel={building.comingSoon ? "Coming soon" : "Not assessed"}
                    />
                  </li>
                );
              })}
            </ul>
          </div>
        </div>
      </PixelPanel>
    </>
  );
}

export { SKILL_BUILDINGS, getSkillBuildingImageSrc };
