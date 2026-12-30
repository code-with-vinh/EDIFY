"use client";

import { notification } from "antd";

export function useNotify() {
  const [api, contextHolder] = notification.useNotification();

  return {
    contextHolder,
    success(message: string, description?: string) {
      api.success({ message, description, placement: "topRight" });
    },
    error(message: string, description?: string) {
      api.error({ message, description, placement: "topRight" });
    },
    info(message: string, description?: string) {
      api.info({ message, description, placement: "topRight" });
    },
  };
}
