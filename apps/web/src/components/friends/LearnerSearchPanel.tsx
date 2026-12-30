"use client";

import { useState } from "react";
import { Avatar, Button, Input, Space, Spin, Tag, Typography, message } from "antd";
import { Search, UserPlus } from "lucide-react";

import {
  searchLearners,
  sendFriendRequest,
  type LearnerPublicProfile,
} from "@/lib/friends-api";

type Props = {
  token: string;
  onChanged: () => void;
};

function relationshipLabel(profile: LearnerPublicProfile) {
  if (profile.relationshipStatus === "ACCEPTED") {
    return <Tag color="green">Friend</Tag>;
  }
  if (profile.relationshipStatus === "PENDING") {
    return <Tag color="gold">Pending</Tag>;
  }
  return null;
}

export function LearnerSearchPanel({ token, onChanged }: Props) {
  const [query, setQuery] = useState("");
  const [results, setResults] = useState<LearnerPublicProfile[]>([]);
  const [loading, setLoading] = useState(false);
  const [sendingId, setSendingId] = useState<string | null>(null);

  async function runSearch() {
    if (query.trim().length < 2) {
      message.info("Enter at least 2 characters to search.");
      return;
    }

    setLoading(true);
    try {
      setResults(await searchLearners(token, query.trim()));
    } catch {
      message.error("Could not search learners.");
    } finally {
      setLoading(false);
    }
  }

  async function sendRequest(receiverId: string) {
    setSendingId(receiverId);
    try {
      await sendFriendRequest(token, receiverId);
      message.success("Friend request sent.");
      await runSearch();
      onChanged();
    } catch {
      message.error("Could not send friend request.");
    } finally {
      setSendingId(null);
    }
  }

  return (
    <Space orientation="vertical" size={16} style={{ width: "100%" }}>
      <Input.Search
        allowClear
        enterButton={<Button type="primary" icon={<Search size={16} />}>Search</Button>}
        loading={loading}
        onChange={(event) => setQuery(event.target.value)}
        onSearch={runSearch}
        placeholder="Search by display name, username, or email"
        value={query}
      />
      <div className="edify-list-stack" aria-busy={loading}>
        {loading ? <Spin /> : null}
        {!loading && !results.length ? (
          <ActionEmptyState
            description="Search by name, username, or email to send friend requests."
            title="Find learners to connect with"
          />
        ) : null}
        {results.map((profile) => (
          <div className="edify-list-row" key={profile.userId}>
            <Space align="start" size={12}>
              <Avatar src={profile.avatarUrl}>{profile.displayName.slice(0, 1).toUpperCase()}</Avatar>
              <div>
                <Typography.Text strong>{profile.displayName}</Typography.Text>
                <br />
                <Space wrap size={8}>
                  <Typography.Text type="secondary">@{profile.username}</Typography.Text>
                  {profile.level ? <Tag>{profile.level}</Tag> : null}
                  {profile.learningSummary ? <Typography.Text type="secondary">{profile.learningSummary}</Typography.Text> : null}
                </Space>
              </div>
            </Space>
            {profile.relationshipStatus ? (
              relationshipLabel(profile)
            ) : (
              <Button
                icon={<UserPlus size={16} />}
                loading={sendingId === profile.userId}
                onClick={() => sendRequest(profile.userId)}
              >
                Add
              </Button>
            )}
          </div>
        ))}
      </div>
    </Space>
  );
}
import { ActionEmptyState } from "@/components/feedback/ActionEmptyState";
