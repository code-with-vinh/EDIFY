"use client";

import { Card, Tag, Typography } from "antd";

import type { UserProfile } from "@/lib/auth-api";

export function ProfileSummary({ user }: { user: UserProfile }) {
  return (
    <Card>
      <Typography.Title level={4}>{user.username}</Typography.Title>
      <Typography.Text type="secondary">{user.email}</Typography.Text>
      <div className="mt-3 flex flex-wrap gap-2">
        {user.roles.map((role) => (
          <Tag key={role} color={role === "ADMIN" ? "red" : role === "STAFF" ? "blue" : "green"}>
            {role}
          </Tag>
        ))}
      </div>
    </Card>
  );
}
