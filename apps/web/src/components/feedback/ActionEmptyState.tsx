"use client";

import { Button } from "antd";
import Link from "next/link";
import type { ReactNode } from "react";

import { MascotCoach } from "@/components/mascot/MascotCoach";

type Props = {
  actionHref?: string;
  actionIcon?: ReactNode;
  actionLabel?: string;
  description: string;
  title: string;
};

export function ActionEmptyState({ actionHref, actionIcon, actionLabel, description, title }: Props) {
  const action =
    actionHref && actionLabel ? (
      <Link href={actionHref}>
        <Button type="primary" icon={actionIcon}>
          {actionLabel}
        </Button>
      </Link>
    ) : null;

  return (
    <div className="edify-empty-state">
      <MascotCoach
        actions={action}
        message={description}
        title={title}
        tone="empty"
        variant="empty"
      />
    </div>
  );
}
