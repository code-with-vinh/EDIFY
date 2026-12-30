"use client";

import { useEffect, useState } from "react";
import { Button, Space, Table, Tag, Typography } from "antd";
import { useRouter } from "next/navigation";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { getStoredToken } from "@/lib/auth";
import { listMyPayments, type PaymentOrder } from "@/lib/payment-api";
import { getCurrentSubscription, type UserSubscription } from "@/lib/subscription-api";

export default function AccountSubscriptionPage() {
  const router = useRouter();
  const [subscription, setSubscription] = useState<UserSubscription | null>(null);
  const [payments, setPayments] = useState<PaymentOrder[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    Promise.all([getCurrentSubscription(token), listMyPayments(token)])
      .then(([subscriptionResponse, paymentResponse]) => {
        setSubscription(subscriptionResponse);
        setPayments(paymentResponse);
      })
      .catch(() => setError("Could not load subscription details."))
      .finally(() => setLoading(false));
  }, [router]);

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading subscription" />
      </AppShell>
    );
  }

  if (error || !subscription) {
    return (
      <AppShell>
        <ErrorState title={error ?? "Subscription is unavailable."} />
      </AppShell>
    );
  }

  return (
    <AppShell>
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2}>Subscription</Typography.Title>
          <Tag color={subscription.active ? "green" : "default"}>{subscription.status}</Tag>
          <Typography.Paragraph type="secondary" style={{ marginTop: 8 }}>
            {subscription.currentPeriodEnd ? `Current period ends ${new Date(subscription.currentPeriodEnd).toLocaleString()}` : "No active Premium period."}
          </Typography.Paragraph>
          <Button type="primary" onClick={() => router.push("/subscription")}>
            View plans
          </Button>
        </div>
        <Table
          rowKey="id"
          dataSource={payments}
          pagination={{ pageSize: 6 }}
          columns={[
            { title: "Order", dataIndex: "orderCode" },
            { title: "Plan", render: (_, record) => record.plan.name },
            { title: "Amount", render: (_, record) => `${Number(record.amount).toLocaleString("vi-VN")} ${record.currency}` },
            { title: "Status", render: (_, record) => <Tag>{record.status}</Tag> },
            { title: "Updated", render: (_, record) => new Date(record.updatedAt).toLocaleString() },
          ]}
        />
      </Space>
    </AppShell>
  );
}
