"use client";

import Image from "next/image";

import { useI18n } from "./LanguageProvider";
import { PixelPanel } from "./PixelPanel";
import { PixelTitleRibbon } from "./PixelTitleRibbon";

type MascotPanelProps = {
  /**
   * Source of the dragon mascot image. Defaults to the talking mascot because
   * this panel always presents an encouraging speech bubble.
   */
  mascotSrc?: string;
};

const DEFAULT_MASCOT_SRC = "/mascot/talk.png";

/**
 * Mascot panel for the left dashboard column (Requirement 3).
 *
 * Renders the brick-red title ribbon showing the dragon's name "PHI PHAI"
 * (Req 3.1), the dragon mascot image, and a speech bubble whose pointer is
 * directed toward the mascot (Req 3.3) containing the encouraging message
 * "Cùng mình xây phố tiếng Anh mỗi ngày nhé!" (Req 3.2).
 *
 * The title and speech text are resolved from the active-locale dictionary
 * (`panel.mascot` / `mascot.speech`) so they follow the language switch.
 */
export function MascotPanel({ mascotSrc = DEFAULT_MASCOT_SRC }: MascotPanelProps) {
  const { t } = useI18n();

  const title = t("panel.mascot");
  const speech = t("mascot.speech");

  return (
    <PixelPanel className="pixel-mascot-panel" ariaLabel={title}>
      <PixelTitleRibbon text={title} align="center" />
      <div className="pixel-mascot-panel__body">
        {/* Speech bubble first in the DOM so its pointer reads as coming from
            the mascot below it; the pointer is drawn toward the mascot. */}
        <div className="pixel-mascot-panel__bubble" role="note">
          {speech}
        </div>
        <div className="pixel-mascot-panel__mascot">
          <Image
            alt="EDIFY dragon mascot PHI PHAI"
            className="pixel-mascot-panel__image"
            height={84}
            src={mascotSrc}
            style={{ transform: "scaleX(-1)" }}
            unoptimized
            width={84}
          />
        </div>
      </div>
    </PixelPanel>
  );
}

export type { MascotPanelProps };
