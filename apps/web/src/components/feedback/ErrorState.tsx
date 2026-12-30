"use client";

import { Alert, Button, Space } from "antd";
import type { ReactNode } from "react";

type Props = {
  action?: ReactNode;
  description?: string;
  onRetry?: () => void;
  title: string;
};

export function ErrorState({ action, description, onRetry, title }: Props) {
  return (
    <Alert
      action={
        action ??
        (onRetry ? (
          <Button size="small" onClick={onRetry}>
            Retry
          </Button>
        ) : null)
      }
      description={
        description ? (
          <Space orientation="vertical" size={8}>
            <span>{description}</span>
          </Space>
        ) : undefined
      }
      showIcon
      title={title}
      type="error"
    />
  );
}
