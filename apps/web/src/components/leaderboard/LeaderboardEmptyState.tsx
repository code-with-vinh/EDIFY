"use client";

import { Button, Empty, Space } from "antd";
import Link from "next/link";

import type { LeaderboardScope } from "@/lib/ranking-api";

type Props = {
  scope: LeaderboardScope;
};

export function LeaderboardEmptyState({ scope }: Props) {
  return (
    <Empty
      description={scope === "FRIENDS" ? "No friend ranking data yet" : "No ranking data for this period"}
    >
      {scope === "FRIENDS" ? (
        <Space>
          <Link href="/friends">
            <Button type="primary">Find friends</Button>
          </Link>
        </Space>
      ) : null}
    </Empty>
  );
}
