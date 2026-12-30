"use client";

import { Avatar, Button, Space, Spin, Typography, message } from "antd";
import { Check, Search, X } from "lucide-react";

import { ActionEmptyState } from "@/components/feedback/ActionEmptyState";
import {
  acceptFriendRequest,
  cancelFriendRequest,
  declineFriendRequest,
  type FriendRequest,
} from "@/lib/friends-api";

type Props = {
  token: string;
  received: FriendRequest[];
  sent: FriendRequest[];
  loading: boolean;
  onChanged: () => void;
};

export function FriendRequestsPanel({ token, received, sent, loading, onChanged }: Props) {
  async function act(action: "accept" | "decline" | "cancel", requestId: number) {
    try {
      if (action === "accept") {
        await acceptFriendRequest(token, requestId);
        message.success("Friend request accepted.");
      } else if (action === "decline") {
        await declineFriendRequest(token, requestId);
        message.success("Friend request declined.");
      } else {
        await cancelFriendRequest(token, requestId);
        message.success("Friend request cancelled.");
      }
      onChanged();
    } catch {
      message.error("Could not update this request.");
    }
  }

  return (
    <Space orientation="vertical" size={24} style={{ width: "100%" }}>
      <section>
        <Typography.Title level={4}>Received requests</Typography.Title>
        <div className="edify-list-stack" aria-busy={loading}>
          {loading ? <Spin /> : null}
          {!loading && !received.length ? (
            <ActionEmptyState
              description="Incoming requests will appear here for review."
              title="No received requests"
            />
          ) : null}
          {received.map((request) => (
            <div className="edify-list-row" key={request.id}>
              <Space align="start" size={12}>
                <Avatar src={request.requester.avatarUrl}>{request.requester.displayName.slice(0, 1)}</Avatar>
                <div>
                  <Typography.Text strong>{request.requester.displayName}</Typography.Text>
                  <br />
                  <Typography.Text type="secondary">@{request.requester.username}</Typography.Text>
                </div>
              </Space>
              <Space wrap>
                <Button type="primary" icon={<Check size={16} />} onClick={() => act("accept", request.id)}>
                  Accept
                </Button>
                <Button icon={<X size={16} />} onClick={() => act("decline", request.id)}>
                  Decline
                </Button>
              </Space>
            </div>
          ))}
        </div>
      </section>

      <section>
        <Typography.Title level={4}>Sent requests</Typography.Title>
        <div className="edify-list-stack" aria-busy={loading}>
          {loading ? <Spin /> : null}
          {!loading && !sent.length ? (
            <ActionEmptyState
              actionIcon={<Search size={16} />}
              actionLabel="Find learners"
              description="Search for learners and send requests to build your study circle."
              title="No sent requests"
            />
          ) : null}
          {sent.map((request) => (
            <div className="edify-list-row" key={request.id}>
              <Space align="start" size={12}>
                <Avatar src={request.receiver.avatarUrl}>{request.receiver.displayName.slice(0, 1)}</Avatar>
                <div>
                  <Typography.Text strong>{request.receiver.displayName}</Typography.Text>
                  <br />
                  <Typography.Text type="secondary">@{request.receiver.username}</Typography.Text>
                </div>
              </Space>
              <Button icon={<X size={16} />} onClick={() => act("cancel", request.id)}>
                Cancel
              </Button>
            </div>
          ))}
        </div>
      </section>
    </Space>
  );
}
