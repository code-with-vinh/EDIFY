"use client";

import { Suspense, useEffect, useMemo, useState } from "react";
import { Alert, Button, Card, Descriptions, Flex, Image, Space, Tag, Typography } from "antd";
import { ArrowLeft, CheckCircle2, RefreshCcw } from "lucide-react";
import { useRouter, useSearchParams } from "next/navigation";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { getStoredToken } from "@/lib/auth";
import {
  createSepayPayment,
  getPaymentOrder,
  type PaymentOrder,
  type PaymentOrderStatus,
  type SepayCheckoutData,
} from "@/lib/payment-api";
import { listSubscriptionPlans, type SubscriptionPlan } from "@/lib/subscription-api";

const TERMINAL_STATUSES = new Set<PaymentOrderStatus>(["SUCCESS", "CANCELLED", "FAILED", "EXPIRED"]);

function money(amount: number, currency: string) {
  return `${Number(amount).toLocaleString("vi-VN")} ${currency}`;
}

function statusTag(status: PaymentOrderStatus) {
  const color = status === "SUCCESS" ? "green" : status === "FAILED" || status === "EXPIRED" ? "red" : status === "CANCELLED" ? "orange" : "blue";
  return <Tag color={color}>{status}</Tag>;
}

function SubscriptionCheckoutContent() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const planId = useMemo(() => Number(searchParams.get("planId")), [searchParams]);
  const orderId = useMemo(() => Number(searchParams.get("orderId")), [searchParams]);
  const [selectedPlan, setSelectedPlan] = useState<SubscriptionPlan | null>(null);
  const [order, setOrder] = useState<PaymentOrder | null>(null);
  const [checkoutUrl, setCheckoutUrl] = useState<string | null>(null);
  const [checkoutData, setCheckoutData] = useState<SepayCheckoutData | null>(null);
  const [loading, setLoading] = useState(true);
  const [confirming, setConfirming] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    const request = orderId
      ? getPaymentOrder(token, orderId).then((response) => {
          setError(null);
          setOrder(response);
          setSelectedPlan(response.plan);
        })
      : listSubscriptionPlans().then((plans) => {
          const plan = plans.find((item) => item.id === planId);
          if (!plan) {
            throw new Error("Selected plan was not found.");
          }
          setError(null);
          setOrder(null);
          setCheckoutUrl(null);
          setCheckoutData(null);
          setSelectedPlan(plan);
        });

    request
      .catch(() => {
        setOrder(null);
        setSelectedPlan(null);
        setCheckoutUrl(null);
        setCheckoutData(null);
        setError("Could not load this checkout.");
      })
      .finally(() => setLoading(false));
  }, [orderId, planId, router]);

  useEffect(() => {
    if (!order || TERMINAL_STATUSES.has(order.status)) {
      return;
    }

    const token = getStoredToken();
    if (!token) {
      return;
    }

    const timer = window.setInterval(() => {
      getPaymentOrder(token, order.id)
        .then(setOrder)
        .catch(() => undefined);
    }, 3000);

    return () => window.clearInterval(timer);
  }, [order]);

  async function confirmPayment() {
    const token = getStoredToken();
    if (!token || !selectedPlan) {
      return;
    }

    setConfirming(true);
    setError(null);

    try {
      const response = await createSepayPayment(token, selectedPlan.id);
      setOrder(response.order);
      setSelectedPlan(response.order.plan);
      setCheckoutUrl(response.checkoutUrl || response.embeddedCheckoutData.qrUrl || null);
      setCheckoutData(response.embeddedCheckoutData);
    } catch {
      setError("Could not create the SePay payment order.");
    } finally {
      setConfirming(false);
    }
  }

  async function refreshStatus() {
    const token = getStoredToken();
    if (!token || !order) {
      return;
    }

    setRefreshing(true);
    try {
      const response = await getPaymentOrder(token, order.id);
      setOrder(response);
    } finally {
      setRefreshing(false);
    }
  }

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Preparing checkout" />
      </AppShell>
    );
  }

  if (error && !selectedPlan && !order) {
    return (
      <AppShell>
        <ErrorState title={error} />
      </AppShell>
    );
  }

  const plan = order?.plan ?? selectedPlan;

  if (!plan) {
    return (
      <AppShell>
        <ErrorState title="Selected plan is unavailable." />
      </AppShell>
    );
  }

  return (
    <AppShell>
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <Flex justify="space-between" gap={12} wrap="wrap" align="center">
          <div>
            <Typography.Title level={2} style={{ marginBottom: 4 }}>
              Checkout
            </Typography.Title>
            <Typography.Text type="secondary">Review your Premium plan before creating the SePay VietQR order.</Typography.Text>
          </div>
          <Button icon={<ArrowLeft size={16} />} onClick={() => router.push("/subscription")}>
            Plans
          </Button>
        </Flex>

        {error ? <Alert showIcon type="error" title={error} /> : null}

        <Card>
          <Space orientation="vertical" size={20} style={{ width: "100%" }}>
            <Flex justify="space-between" gap={12} wrap="wrap" align="start">
              <div>
                <Typography.Title level={3} style={{ marginTop: 0, marginBottom: 4 }}>
                  {plan.name}
                </Typography.Title>
                <Typography.Text type="secondary">{plan.durationDays} days of Premium access</Typography.Text>
              </div>
              <Typography.Title level={3} style={{ margin: 0 }}>
                {money(plan.priceAmount, plan.currency)}
              </Typography.Title>
            </Flex>

            <Space wrap>
              {plan.benefits.map((benefit) => (
                <Tag key={benefit}>{benefit}</Tag>
              ))}
            </Space>

            {!order ? (
              <Button type="primary" icon={<CheckCircle2 size={16} />} loading={confirming} onClick={confirmPayment}>
                Confirm payment
              </Button>
            ) : (
              <Space orientation="vertical" size={18} style={{ width: "100%" }}>
                <Alert
                  showIcon
                  type={order.status === "SUCCESS" ? "success" : order.status === "FAILED" || order.status === "EXPIRED" ? "error" : "info"}
                  title={
                    <Space wrap>
                      <span>Order {order.orderCode}</span>
                      {statusTag(order.status)}
                    </Space>
                  }
                  description="Premium is activated only after EDIFY verifies the successful SePay webhook on the backend."
                />

                {checkoutUrl && order.status !== "SUCCESS" ? (
                  <Flex gap={24} wrap="wrap" align="center">
                    <Image
                      src={checkoutUrl}
                      alt={`SePay QR for order ${order.orderCode}`}
                      width={240}
                      height={240}
                      preview={false}
                      style={{ borderRadius: 8, border: "1px solid #e5e7eb" }}
                    />
                    <Descriptions column={1} size="small" bordered style={{ minWidth: 280, flex: 1 }}>
                      <Descriptions.Item label="Amount">{money(order.amount, order.currency)}</Descriptions.Item>
                      <Descriptions.Item label="Transfer content">{checkoutData?.description ?? order.orderCode}</Descriptions.Item>
                      {checkoutData?.bankCode ? <Descriptions.Item label="Bank">{checkoutData.bankCode}</Descriptions.Item> : null}
                      {checkoutData?.accountNumber ? <Descriptions.Item label="Account">{checkoutData.accountNumber}</Descriptions.Item> : null}
                    </Descriptions>
                  </Flex>
                ) : (
                  <Typography.Paragraph type="secondary" style={{ marginBottom: 0 }}>
                    {order.verificationSummary ?? "The payment order is waiting for SePay verification."}
                  </Typography.Paragraph>
                )}

                <Space wrap>
                  <Button icon={<RefreshCcw size={16} />} loading={refreshing} onClick={refreshStatus}>
                    Refresh status
                  </Button>
                  {order.status === "CANCELLED" || order.status === "FAILED" || order.status === "EXPIRED" ? (
                    <Button type="primary" onClick={() => router.push(`/subscription/checkout?planId=${order.plan.id}`)}>
                      Retry payment
                    </Button>
                  ) : null}
                </Space>
              </Space>
            )}
          </Space>
        </Card>
      </Space>
    </AppShell>
  );
}

export default function SubscriptionCheckoutPage() {
  return (
    <Suspense
      fallback={
        <AppShell>
          <LoadingState label="Preparing checkout" />
        </AppShell>
      }
    >
      <SubscriptionCheckoutContent />
    </Suspense>
  );
}
