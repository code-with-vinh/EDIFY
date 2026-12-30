"use client";

import { Button, Segmented, Space } from "antd";
import { CalendarDays, Trophy, Users } from "lucide-react";

import type { LeaderboardScope, RankingPeriod } from "@/lib/ranking-api";

type Props = {
  scope: LeaderboardScope;
  period: RankingPeriod;
  previousWeek: boolean;
  onScopeChange: (scope: LeaderboardScope) => void;
  onPeriodChange: (period: RankingPeriod) => void;
  onPreviousWeekChange: (previous: boolean) => void;
};

export function LeaderboardControls({
  scope,
  period,
  previousWeek,
  onScopeChange,
  onPeriodChange,
  onPreviousWeekChange,
}: Props) {
  return (
    <Space wrap size={12}>
      <Segmented
        options={[
          { label: <Space size={6}><Trophy size={14} />Global</Space>, value: "GLOBAL" },
          { label: <Space size={6}><Users size={14} />Friends</Space>, value: "FRIENDS" },
        ]}
        onChange={(value) => onScopeChange(value as LeaderboardScope)}
        value={scope}
      />
      <Segmented
        options={[
          { label: <Space size={6}><CalendarDays size={14} />Daily</Space>, value: "DAILY" },
          { label: "Weekly", value: "WEEKLY" },
        ]}
        onChange={(value) => onPeriodChange(value as RankingPeriod)}
        value={period}
      />
      {period === "WEEKLY" ? (
        <Button onClick={() => onPreviousWeekChange(!previousWeek)}>
          {previousWeek ? "Current week" : "Previous week"}
        </Button>
      ) : null}
    </Space>
  );
}
