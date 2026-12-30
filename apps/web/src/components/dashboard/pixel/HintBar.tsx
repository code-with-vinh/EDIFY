"use client";

import { Lightbulb } from "lucide-react";

import { useI18n } from "./LanguageProvider";

/**
 * Instructional hint bar for the center column (Requirement 7).
 *
 * Renders a beige bar directly below the {@link SkillCityPanel} at the same
 * width as its container (the center column), containing a light-bulb icon and
 * the hint text "Click vào từng tòa nhà để học và nâng cấp kỹ năng tương ứng!"
 * (Req 7.1). Because the bar is `width: 100%` of the center column and is
 * rendered as the sibling immediately following the skill-city panel, it lines
 * up flush with the panel above it (Req 7.2).
 *
 * The hint text is resolved from the active-locale dictionary (`hint.text`) so
 * it follows the language switch.
 */
export function HintBar() {
  const { t } = useI18n();

  return (
    <div className="pixel-hint-bar" role="note">
      <Lightbulb className="pixel-hint-bar__icon" aria-hidden="true" size={22} />
      <span className="pixel-hint-bar__text">{t("hint.text")}</span>
    </div>
  );
}
