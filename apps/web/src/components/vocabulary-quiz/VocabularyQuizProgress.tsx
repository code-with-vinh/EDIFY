"use client";

import { Progress, Space, Tag, Typography } from "antd";

export function VocabularyQuizProgress({
  current,
  total,
  answered,
}: {
  current: number;
  total: number;
  answered: number;
}) {
  return (
    <Space orientation="vertical" size={8} style={{ width: "100%" }}>
      <Space wrap style={{ justifyContent: "space-between", width: "100%" }}>
        <Typography.Text strong>
          Question {current} of {total}
        </Typography.Text>
        <Tag color={answered === total ? "green" : "blue"}>
          {answered}/{total} answered
        </Tag>
      </Space>
      <Progress
        percent={Math.round((answered / Math.max(total, 1)) * 100)}
        strokeColor="#788417"
        railColor="#ebe6d6"
      />
    </Space>
  );
}
