"use client";

import type { ReactNode } from "react";

type PixelPanelProps = {
  children: ReactNode;
  className?: string;
  /**
   * When provided, the panel is exposed as a labelled region so assistive
   * technologies can announce it. Omit for purely decorative containers.
   */
  ariaLabel?: string;
};

/**
 * Beige framed container with a dark pixel border and a soft shadow.
 *
 * The visual treatment is driven entirely by the pixel-art CSS variables
 * declared in `pixel-dashboard.css` (`--pixel-panel-bg`, `--pixel-border`,
 * `--pixel-panel-radius`, ...), so the panel inherits the shared theme and
 * stays consistent across every dashboard column (Requirement 11.1).
 */
export function PixelPanel({ children, className, ariaLabel }: PixelPanelProps) {
  const classes = className ? `pixel-panel ${className}` : "pixel-panel";

  return (
    <section
      className={classes}
      // Only promote to a labelled region when a label is supplied; otherwise
      // leave it as a generic <section> with no implicit landmark name.
      role={ariaLabel ? "region" : undefined}
      aria-label={ariaLabel}
    >
      {children}
    </section>
  );
}

export type { PixelPanelProps };
