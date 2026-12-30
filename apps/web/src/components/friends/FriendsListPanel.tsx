"use client";

import { Avatar, Button, Popconfirm, Space, Spin, Tag, Typography, message } from "antd";
import { Search, UserMinus } from "lucide-react";

import { ActionEmptyState } from "@/components/feedback/ActionEmptyState";
import { removeFriend, type FriendProfile } from "@/lib/friends-api";

type Props = {
  token: string;
  friends: FriendProfile[];
  loading: boolean;
  onChanged: () => void;
};

export function FriendsListPanel({ token, friends, loading, onChanged }: Props) {
  async function remove(friendUserId: string) {
    try {
      await removeFriend(token, friendUserId);
      message.success("Friend removed.");
      onChanged();
    } catch {
      message.error("Could not remove friend.");
    }
  }

  return (
    <div className="edify-list-stack" aria-busy={loading}>
      {loading ? <Spin /> : null}
      {!loading && !friends.length ? (
        <ActionEmptyState
          actionIcon={<Search size={16} />}
          actionLabel="Find learners"
          description="Add classmates or peers to compare progress in the friends leaderboard."
          title="No friends yet"
        />
      ) : null}
      {friends.map((friend) => (
        <div className="edify-list-row" key={friend.userId}>
          <Space align="start" size={12}>
            <Avatar src={friend.avatarUrl}>{friend.displayName.slice(0, 1)}</Avatar>
            <div>
              <Typography.Text strong>{friend.displayName}</Typography.Text>
              <br />
              <Space wrap size={8}>
                <Typography.Text type="secondary">@{friend.username}</Typography.Text>
                {friend.level ? <Tag>{friend.level}</Tag> : null}
              </Space>
            </div>
          </Space>
          <Popconfirm title="Remove friend?" okText="Remove" onConfirm={() => remove(friend.userId)}>
            <Button danger icon={<UserMinus size={16} />}>
              Remove
            </Button>
          </Popconfirm>
        </div>
      ))}
    </div>
  );
}
