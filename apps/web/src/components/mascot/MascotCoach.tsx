"use client";

import Image from "next/image";
import type { ReactNode } from "react";

type MascotCoachTone = "coach" | "success" | "review" | "celebration" | "empty";
type MascotCoachVariant = "inline" | "compact" | "bubble" | "empty";
export type MascotAction = "point" | "clap" | "sad" | "talk" | "idle";

const mascotImages: Record<MascotAction, string> = {
  point: "/mascot/chi_tay.png",
  clap: "/mascot/clap_hand.png",
  sad: "/mascot/sad.png",
  talk: "/mascot/talk.png",
  idle: "/mascot/Mascot.png",
};

const defaultActionByTone: Record<MascotCoachTone, MascotAction> = {
  coach: "talk",
  success: "clap",
  review: "sad",
  celebration: "clap",
  empty: "point",
};

type Props = {
  action?: MascotAction;
  actions?: ReactNode;
  className?: string;
  imageSize?: number;
  message: string;
  title?: string;
  tone?: MascotCoachTone;
  variant?: MascotCoachVariant;
};

export function MascotCoach({
  action,
  actions,
  className,
  imageSize = 76,
  message,
  title = "Edi Dragon",
  tone = "coach",
  variant = "inline",
}: Props) {
  const resolvedAction = action ?? defaultActionByTone[tone];
  const classes = [
    "edify-mascot-coach",
    `edify-mascot-coach--${variant}`,
    `edify-mascot-coach--${tone}`,
    className ?? "",
  ]
    .filter(Boolean)
    .join(" ");

  return (
    <aside className={classes} aria-label={`${title} note`}>
      <Image
        alt={`EDIFY dragon mascot ${resolvedAction} action`}
        className="edify-mascot-coach-image"
        height={imageSize}
        src={mascotImages[resolvedAction]}
        unoptimized
        width={imageSize}
      />
      <div className="edify-mascot-coach-bubble" role="note">
        {title ? <strong>{title}</strong> : null}
        <span>{message}</span>
        {actions ? <div className="edify-mascot-coach-actions">{actions}</div> : null}
      </div>
    </aside>
  );
}
