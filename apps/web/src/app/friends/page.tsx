"use client";

import { useCallback, useEffect, useState } from "react";
import { Badge, Card, Col, Row, Space, Tabs, Typography } from "antd";
import { useRouter } from "next/navigation";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { FriendRequestsPanel } from "@/components/friends/FriendRequestsPanel";
import { FriendsListPanel } from "@/components/friends/FriendsListPanel";
import { LearnerSearchPanel } from "@/components/friends/LearnerSearchPanel";
import { AppShell } from "@/components/layout/AppShell";
import { getStoredToken } from "@/lib/auth";
import {
  getFriends,
  getReceivedFriendRequests,
  getSentFriendRequests,
  type FriendProfile,
  type FriendRequest,
} from "@/lib/friends-api";

export default function FriendsPage() {
  const router = useRouter();
  const [token, setToken] = useState<string | null>(null);
  const [friends, setFriends] = useState<FriendProfile[]>([]);
  const [received, setReceived] = useState<FriendRequest[]>([]);
  const [sent, setSent] = useState<FriendRequest[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async (authToken: string) => {
    setLoading(true);
    try {
      const [friendRows, receivedRows, sentRows] = await Promise.all([
        getFriends(authToken),
        getReceivedFriendRequests(authToken),
        getSentFriendRequests(authToken),
      ]);
      setToken(authToken);
      setFriends(friendRows);
      setReceived(receivedRows);
      setSent(sentRows);
      setError(null);
    } catch {
      setError("Could not load friends and requests.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const storedToken = getStoredToken();
    if (!storedToken) {
      router.replace("/login");
      return;
    }
    const timer = window.setTimeout(() => load(storedToken), 0);
    return () => window.clearTimeout(timer);
  }, [load, router]);

  function refresh() {
    if (token) {
      load(token);
      window.dispatchEvent(new Event("edify-friend-requests-change"));
    }
  }

  if (!token || loading) {
    return (
      <AppShell>
        <LoadingState label="Loading friends" />
      </AppShell>
    );
  }

  if (error) {
    return (
      <AppShell>
        <ErrorState title={error} />
      </AppShell>
    );
  }

  return (
    <AppShell>
      <Space orientation="vertical" size={24} style={{ width: "100%" }}>
        <Row gutter={[16, 16]} align="middle" justify="space-between">
          <Col>
            <Typography.Title level={2} style={{ marginBottom: 4 }}>
              Friends
            </Typography.Title>
            <Typography.Text type="secondary">
              Find learners, manage requests, and build a smaller leaderboard circle.
            </Typography.Text>
          </Col>
          <Col>
            <Badge count={received.length} overflowCount={99} />
          </Col>
        </Row>

        <Card>
          <Tabs
            items={[
              {
                key: "friends",
                label: `Friends (${friends.length})`,
                children: <FriendsListPanel token={token} friends={friends} loading={loading} onChanged={refresh} />,
              },
              {
                key: "requests",
                label: `Requests (${received.length})`,
                children: (
                  <FriendRequestsPanel
                    token={token}
                    received={received}
                    sent={sent}
                    loading={loading}
                    onChanged={refresh}
                  />
                ),
              },
              {
                key: "search",
                label: "Find learners",
                children: <LearnerSearchPanel token={token} onChanged={refresh} />,
              },
            ]}
          />
        </Card>
      </Space>
    </AppShell>
  );
}
