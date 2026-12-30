"use client";

import { Card, Col, Row, Statistic, Typography, Button, Space, Badge } from "antd";
import { Trophy, Users } from "lucide-react";
import Link from "next/link";

import type { RankingSummary } from "@/lib/ranking-api";

type Props = {
  summary: RankingSummary | null;
};

function rankValue(rank: number | null | undefined) {
  return rank ? `#${rank}` : "Unranked";
}

export function RankingSummaryCard({ summary }: Props) {
  return (
    <Card
      title={
        <Space>
          <Trophy size={18} />
          Ranking
        </Space>
      }
      extra={
        <Link href="/leaderboard">
          <Button type="link">Open</Button>
        </Link>
      }
    >
      <Row gutter={[16, 16]}>
        <Col xs={12} md={6}>
          <Statistic title="Today XP" value={summary?.todayPoints ?? 0} />
        </Col>
        <Col xs={12} md={6}>
          <Statistic title="Today global" value={rankValue(summary?.todayGlobalRank)} />
        </Col>
        <Col xs={12} md={6}>
          <Statistic title="Week XP" value={summary?.weeklyPoints ?? 0} />
        </Col>
        <Col xs={12} md={6}>
          <Statistic title="Week friends" value={rankValue(summary?.weeklyFriendRank)} />
        </Col>
      </Row>
      <Space wrap size={16} style={{ marginTop: 16 }}>
        <Typography.Text type="secondary">Streak: {summary?.currentStreak ?? 0} days</Typography.Text>
        <Typography.Text type="secondary">
          <Users size={14} style={{ verticalAlign: "-2px" }} /> {summary?.friendCount ?? 0} friends
        </Typography.Text>
        <Badge count={summary?.friendRequestCount ?? 0} overflowCount={99}>
          <Link href="/friends">
            <Button size="small">Requests</Button>
          </Link>
        </Badge>
      </Space>
    </Card>
  );
}
