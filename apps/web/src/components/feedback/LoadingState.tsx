"use client";

import { Flex, Skeleton, Typography } from "antd";

export function LoadingState({ label = "Loading" }: { label?: string }) {
  return (
    <Flex vertical gap={12} aria-busy="true" aria-live="polite">
      <Typography.Text type="secondary">{label}</Typography.Text>
      <Skeleton active paragraph={{ rows: 3 }} title={{ width: "40%" }} />
    </Flex>
  );
}
