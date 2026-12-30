"use client";

import { useEffect, useState } from "react";
import { Button, Card, Col, Row, Space, Tag, Typography } from "antd";
import { CreditCard, Crown } from "lucide-react";
import { useRouter } from "next/navigation";

import { AppShell } from "@/components/layout/AppShell";
import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { getStoredToken } from "@/lib/auth";
import { listSubscriptionPlans, type SubscriptionPlan } from "@/lib/subscription-api";

// Phase 2 smoke: build verifies this route; manual checkout covers login redirect and plan selection.
export default function SubscriptionPage() {
  const router = useRouter();
  const [plans, setPlans] = useState<SubscriptionPlan[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    listSubscriptionPlans()
      .then(setPlans)
      .catch(() => setError("Could not load Premium plans."))
      .finally(() => setLoading(false));
  }, []);

  function startCheckout(plan: SubscriptionPlan) {
    if (!getStoredToken()) {
      router.push("/login");
      return;
    }
    router.push(`/subscription/checkout?planId=${plan.id}`);
  }

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading Premium plans" />
      </AppShell>
    );
  }

  if (error) {
    return (
      <AppShell>
        <ErrorState title={error} />
      </AppShell>
    );
  }

  return (
    <AppShell>
      <Space orientation="vertical" size={24} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2}>Premium</Typography.Title>
          <Typography.Text type="secondary">
            Choose a plan to unlock Premium lessons, unlimited quizzes, and advanced recommendations.
          </Typography.Text>
        </div>
        <Row gutter={[16, 24]}>
          {plans.map((plan) => {
            const popular = plan.durationDays === 30 || plan.name.toLowerCase().includes("1-month");

            return (
              <Col xs={24} md={12} xl={8} key={plan.id}>
                <Card className={popular ? "edify-pricing-card is-popular" : "edify-pricing-card"}>
                  {popular ? (
                    <span className="edify-pricing-crown" aria-label="Popular plan">
                      <Crown size={22} />
                    </span>
                  ) : null}
                  <Space orientation="vertical" size={16} style={{ width: "100%" }}>
                    <Space style={{ width: "100%", justifyContent: "space-between" }} align="start">
                      <Typography.Title level={3} style={{ margin: 0 }}>
                        {plan.name}
                      </Typography.Title>
                      {popular ? <Tag color="gold">Popular</Tag> : null}
                    </Space>
                    <div>
                      <Typography.Title level={2} style={{ marginBottom: 0 }}>
                        {Number(plan.priceAmount).toLocaleString("vi-VN")} {plan.currency}
                      </Typography.Title>
                      <Typography.Text type="secondary">{plan.durationDays} days of Premium access</Typography.Text>
                    </div>
                    <Space wrap>
                      {plan.benefits.map((benefit) => (
                        <Tag key={benefit}>{benefit}</Tag>
                      ))}
                    </Space>
                    <Button type="primary" icon={<CreditCard size={16} />} onClick={() => startCheckout(plan)}>
                      Choose plan
                    </Button>
                  </Space>
                </Card>
              </Col>
            );
          })}
        </Row>
      </Space>
    </AppShell>
  );
}
