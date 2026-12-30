"use client";

import { Card, Col, Row, Statistic, Typography } from "antd";

import type { LeaderboardEntry, RankingPeriod } from "@/lib/ranking-api";

type Props = {
  entry: LeaderboardEntry | null;
  period: RankingPeriod;
};

export function CurrentRankCard({ entry, period }: Props) {
  return (
    <Card>
      <Row gutter={[16, 16]} align="middle">
        <Col xs={24} md={10}>
          <Typography.Text type="secondary">Your {period === "DAILY" ? "daily" : "weekly"} rank</Typography.Text>
          <Typography.Title level={3} style={{ margin: 0 }}>
            {entry?.rankPosition ? `#${entry.rankPosition}` : "Unranked"}
          </Typography.Title>
        </Col>
        <Col xs={12} md={7}>
          <Statistic title="XP" value={entry?.points ?? 0} />
        </Col>
        <Col xs={12} md={7}>
          <Statistic title="Activities" value={entry?.completedActivities ?? 0} />
        </Col>
      </Row>
    </Card>
  );
}
