"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { Card, Col, Row, Space, Typography } from "antd";
import { useRouter } from "next/navigation";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { CurrentRankCard } from "@/components/leaderboard/CurrentRankCard";
import { LeaderboardControls } from "@/components/leaderboard/LeaderboardControls";
import { LeaderboardEmptyState } from "@/components/leaderboard/LeaderboardEmptyState";
import { LeaderboardTable } from "@/components/leaderboard/LeaderboardTable";
import { getStoredToken } from "@/lib/auth";
import {
  getLeaderboard,
  type LeaderboardResponse,
  type LeaderboardScope,
  type RankingPeriod,
} from "@/lib/ranking-api";

function mondayKeyFor(date: Date) {
  const copy = new Date(date);
  const day = copy.getDay() || 7;
  copy.setDate(copy.getDate() - day + 1);
  return copy.toISOString().slice(0, 10);
}

export default function LeaderboardPage() {
  const router = useRouter();
  const [token, setToken] = useState<string | null>(null);
  const [scope, setScope] = useState<LeaderboardScope>("GLOBAL");
  const [period, setPeriod] = useState<RankingPeriod>("DAILY");
  const [previousWeek, setPreviousWeek] = useState(false);
  const [leaderboard, setLeaderboard] = useState<LeaderboardResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const periodKey = useMemo(() => {
    if (period !== "WEEKLY" || !previousWeek) {
      return undefined;
    }
    const previous = new Date();
    previous.setDate(previous.getDate() - 7);
    return mondayKeyFor(previous);
  }, [period, previousWeek]);

  const load = useCallback(async (authToken: string) => {
    setLoading(true);
    try {
      setLeaderboard(await getLeaderboard(authToken, scope, period, periodKey));
      setToken(authToken);
      setError(null);
    } catch {
      setError("Could not load the leaderboard.");
    } finally {
      setLoading(false);
    }
  }, [period, periodKey, scope]);

  useEffect(() => {
    const storedToken = getStoredToken();
    if (!storedToken) {
      router.replace("/login");
      return;
    }
    const timer = window.setTimeout(() => load(storedToken), 0);
    return () => window.clearTimeout(timer);
  }, [load, router]);

  return (
    <AppShell>
      <Space orientation="vertical" size={24} style={{ width: "100%" }}>
        <Row gutter={[16, 16]} align="middle" justify="space-between">
          <Col>
            <Typography.Title level={2} style={{ marginBottom: 4 }}>
              Leaderboard
            </Typography.Title>
            <Typography.Text type="secondary">
              Compare earned XP by day or week.
            </Typography.Text>
          </Col>
          <Col>
            <LeaderboardControls
              scope={scope}
              period={period}
              previousWeek={previousWeek}
              onScopeChange={setScope}
              onPeriodChange={(nextPeriod) => {
                setPeriod(nextPeriod);
                if (nextPeriod === "DAILY") {
                  setPreviousWeek(false);
                }
              }}
              onPreviousWeekChange={setPreviousWeek}
            />
          </Col>
        </Row>

        {loading || !token ? (
          <LoadingState label="Loading leaderboard" />
        ) : error ? (
          <ErrorState title={error} />
        ) : leaderboard ? (
          <>
            <CurrentRankCard entry={leaderboard.currentStudent} period={period} />
            <Card>
              {leaderboard.entries.length ? (
                <LeaderboardTable entries={leaderboard.entries} period={period} />
              ) : (
                <LeaderboardEmptyState scope={scope} />
              )}
            </Card>
          </>
        ) : null}
      </Space>
    </AppShell>
  );
}
