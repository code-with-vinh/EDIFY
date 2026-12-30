"use client";

type PixelTitleRibbonProps = {
  /** Ribbon text, e.g. "NHÂN VẬT". Rendered uppercase via CSS. */
  text: string;
  /** Horizontal alignment of the ribbon text. Defaults to "left". */
  align?: "left" | "center";
};

/**
 * Brick-red title ribbon with white uppercase text and a consistent height
 * across panels (Requirement 11.1, `docs/layout.md` §12).
 *
 * Colours, height and typography come from the pixel-art CSS variables in
 * `pixel-dashboard.css` (`--pixel-ribbon-bg`, `--pixel-ribbon-text`,
 * `--pixel-font-title`, ...). The uppercase transform is applied in CSS so
 * the original `text` (including Vietnamese diacritics) is preserved in the
 * DOM and accessible name.
 */
export function PixelTitleRibbon({ text, align = "left" }: PixelTitleRibbonProps) {
  return (
    <div className={`pixel-title-ribbon pixel-title-ribbon--${align}`}>
      <span className="pixel-title-ribbon__text">{text}</span>
    </div>
  );
}

export type { PixelTitleRibbonProps };
