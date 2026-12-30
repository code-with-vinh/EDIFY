"use client";

import { Avatar, Space, Table, Tag, Typography } from "antd";
import type { ColumnsType } from "antd/es/table";

import type { LeaderboardEntry, RankingPeriod } from "@/lib/ranking-api";

type Props = {
  entries: LeaderboardEntry[];
  period: RankingPeriod;
};

function rankTag(rank: number | null) {
  if (!rank) {
    return <Tag>--</Tag>;
  }
  if (rank === 1) {
    return <Tag color="gold">#1</Tag>;
  }
  if (rank === 2) {
    return <Tag color="blue">#2</Tag>;
  }
  if (rank === 3) {
    return <Tag color="purple">#3</Tag>;
  }
  return <Tag>#{rank}</Tag>;
}

export function LeaderboardTable({ entries, period }: Props) {
  const columns: ColumnsType<LeaderboardEntry> = [
    {
      title: "Rank",
      dataIndex: "rankPosition",
      width: 100,
      render: rankTag,
    },
    {
      title: "Learner",
      dataIndex: "displayName",
      render: (_, row) => (
        <Space>
          <Avatar src={row.avatarUrl}>{row.displayName.slice(0, 1).toUpperCase()}</Avatar>
          <Space orientation="vertical" size={0}>
            <Typography.Text strong={row.currentStudent}>{row.displayName}</Typography.Text>
            {row.level ? <Typography.Text type="secondary">{row.level}</Typography.Text> : null}
          </Space>
          {row.currentStudent ? <Tag color="green">You</Tag> : null}
        </Space>
      ),
    },
    {
      title: "XP",
      dataIndex: "points",
      align: "right",
      sorter: (a, b) => a.points - b.points,
    },
    {
      title: period === "DAILY" ? "Activities" : "Active days",
      dataIndex: period === "DAILY" ? "completedActivities" : "activeDays",
      align: "right",
    },
  ];

  return (
    <Table
      columns={columns}
      dataSource={entries}
      pagination={false}
      rowClassName={(row) => (row.currentStudent ? "edify-current-rank-row" : "")}
      rowKey={(row) => row.userId}
      scroll={{ x: 680 }}
    />
  );
}
