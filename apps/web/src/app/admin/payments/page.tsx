"use client";

import { useEffect, useMemo, useState, type ReactNode } from "react";
import { Alert, Card, Col, Row, Select, Space, Statistic, Table, Tabs, Tag, Typography } from "antd";
import type { ColumnsType } from "antd/es/table";
import { AlertTriangle, CircleDollarSign, ReceiptText, TrendingUp, Users } from "lucide-react";
import { useRouter } from "next/navigation";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { canAccessAdminRoutes, getStoredToken } from "@/lib/auth";
import {
  listAdminPaymentOrders,
  listAdminSubscriptions,
  type AdminSubscription,
  type PaymentOrder,
  type PaymentOrderStatus,
} from "@/lib/payment-api";

type StatusFilter = PaymentOrderStatus | "ALL";

type ChartPoint = {
  label: string;
  value: number;
};

type PaymentAnalytics = {
  totalOrders: number;
  successfulOrders: number;
  pendingOrders: number;
  failedOrders: number;
  grossRevenue: number;
  averageOrderValue: number;
  completionRate: number;
  activeSubscriptions: number;
  expiringSoon: number;
  revenueTrend: ChartPoint[];
  statusBreakdown: ChartPoint[];
  planRevenue: ChartPoint[];
};

const pendingStatuses = new Set<PaymentOrderStatus>(["PENDING", "CHECKOUT_OPENED"]);
const failedStatuses = new Set<PaymentOrderStatus>(["CANCELLED", "FAILED", "EXPIRED"]);

function amount(order: PaymentOrder) {
  return Number(order.amount) || 0;
}

function formatMoney(value: number, currency = "VND") {
  return new Intl.NumberFormat("vi-VN", {
    style: "currency",
    currency,
    maximumFractionDigits: 0,
  }).format(value);
}

function formatDateTime(value: string | null) {
  if (!value) {
    return "None";
  }

  return new Intl.DateTimeFormat("vi-VN", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}

function dayLabel(value: string) {
  return new Intl.DateTimeFormat("en", { month: "short", day: "numeric" }).format(new Date(value));
}

function statusColor(status: PaymentOrderStatus | AdminSubscription["status"]) {
  switch (status) {
    case "SUCCESS":
    case "ACTIVE":
      return "green";
    case "PENDING":
    case "CHECKOUT_OPENED":
      return "gold";
    case "FAILED":
    case "CANCELLED":
    case "EXPIRED":
      return "red";
    default:
      return "default";
  }
}

function buildAnalytics(
  orders: PaymentOrder[],
  subscriptions: AdminSubscription[],
  snapshotNow: Date,
): PaymentAnalytics {
  const successfulOrders = orders.filter((order) => order.status === "SUCCESS");
  const pendingOrders = orders.filter((order) => pendingStatuses.has(order.status)).length;
  const failedOrders = orders.filter((order) => failedStatuses.has(order.status)).length;
  const grossRevenue = successfulOrders.reduce((total, order) => total + amount(order), 0);
  const activeSubscriptions = subscriptions.filter((subscription) => subscription.active).length;
  const sevenDaysFromSnapshot = snapshotNow.getTime() + 7 * 24 * 60 * 60 * 1000;
  const expiringSoon = subscriptions.filter((subscription) => {
    if (!subscription.active || !subscription.currentPeriodEnd) {
      return false;
    }

    const endTime = new Date(subscription.currentPeriodEnd).getTime();
    return endTime >= snapshotNow.getTime() && endTime <= sevenDaysFromSnapshot;
  }).length;

  const revenueByDate = new Map<string, number>();
  successfulOrders.forEach((order) => {
    const key = order.updatedAt.slice(0, 10);
    revenueByDate.set(key, (revenueByDate.get(key) ?? 0) + amount(order));
  });

  const statusByName = new Map<string, number>();
  orders.forEach((order) => {
    statusByName.set(order.status, (statusByName.get(order.status) ?? 0) + 1);
  });

  const revenueByPlan = new Map<string, number>();
  successfulOrders.forEach((order) => {
    revenueByPlan.set(order.plan.name, (revenueByPlan.get(order.plan.name) ?? 0) + amount(order));
  });

  return {
    totalOrders: orders.length,
    successfulOrders: successfulOrders.length,
    pendingOrders,
    failedOrders,
    grossRevenue,
    averageOrderValue: successfulOrders.length ? grossRevenue / successfulOrders.length : 0,
    completionRate: orders.length ? Math.round((successfulOrders.length / orders.length) * 100) : 0,
    activeSubscriptions,
    expiringSoon,
    revenueTrend: [...revenueByDate.entries()]
      .sort(([left], [right]) => left.localeCompare(right))
      .slice(-10)
      .map(([date, value]) => ({ label: dayLabel(date), value })),
    statusBreakdown: [...statusByName.entries()].map(([label, value]) => ({ label, value })),
    planRevenue: [...revenueByPlan.entries()]
      .sort((left, right) => right[1] - left[1])
      .map(([label, value]) => ({ label, value })),
  };
}

function MetricCard({
  icon,
  title,
  value,
  suffix,
}: {
  icon: ReactNode;
  title: string;
  value: string | number;
  suffix?: string;
}) {
  return (
    <Card className="edify-admin-metric-card">
      <Space align="center" size={12}>
        <span className="edify-admin-metric-icon">{icon}</span>
        <Statistic title={title} value={value} suffix={suffix} />
      </Space>
    </Card>
  );
}

function BarChartCard({
  title,
  data,
  formatter,
}: {
  title: string;
  data: ChartPoint[];
  formatter?: (value: number) => string;
}) {
  const maxValue = Math.max(...data.map((point) => point.value), 1);

  return (
    <Card title={title}>
      {data.length ? (
        <div className="edify-admin-chart" aria-label={title}>
          {data.map((point) => (
            <div className="edify-admin-chart-row" key={point.label}>
              <span className="edify-admin-chart-label">{point.label}</span>
              <span className="edify-admin-chart-track">
                <span className="edify-admin-chart-bar" style={{ width: `${Math.max(4, (point.value / maxValue) * 100)}%` }} />
              </span>
              <span className="edify-admin-chart-value">{formatter ? formatter(point.value) : point.value}</span>
            </div>
          ))}
        </div>
      ) : (
        <Typography.Text type="secondary">No data available.</Typography.Text>
      )}
    </Card>
  );
}

function StatusSummaryCard({ data }: { data: ChartPoint[] }) {
  const total = data.reduce((sum, item) => sum + item.value, 0);

  return (
    <Card title="Order status distribution">
      {data.length ? (
        <div className="edify-admin-status-stack">
          <div className="edify-admin-status-bar" aria-label="Order status distribution">
            {data.map((item) => (
              <span
                className={`edify-admin-status-segment is-${item.label.toLowerCase().replaceAll("_", "-")}`}
                key={item.label}
                style={{ width: `${(item.value / Math.max(total, 1)) * 100}%` }}
              />
            ))}
          </div>
          <div className="edify-admin-status-legend">
            {data.map((item) => (
              <span key={item.label}>
                <Tag color={statusColor(item.label as PaymentOrderStatus)}>{item.label}</Tag>
                {item.value}
              </span>
            ))}
          </div>
        </div>
      ) : (
        <Typography.Text type="secondary">No orders yet.</Typography.Text>
      )}
    </Card>
  );
}

// Phase 2 smoke: build verifies this route; controller tests cover ADMIN-only payment audit access.
export default function AdminPaymentsPage() {
  const router = useRouter();
  const [orders, setOrders] = useState<PaymentOrder[]>([]);
  const [subscriptions, setSubscriptions] = useState<AdminSubscription[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("ALL");
  const [snapshotNow] = useState(() => new Date());

  useEffect(() => {
    const token = getStoredToken();
    if (!token || !canAccessAdminRoutes()) {
      router.replace("/login");
      return;
    }

    Promise.all([listAdminPaymentOrders(token), listAdminSubscriptions(token)])
      .then(([orderResponse, subscriptionResponse]) => {
        setOrders(orderResponse);
        setSubscriptions(subscriptionResponse);
      })
      .catch(() => setError("Could not load payment administration data."))
      .finally(() => setLoading(false));
  }, [router]);

  const analytics = useMemo(
    () => buildAnalytics(orders, subscriptions, snapshotNow),
    [orders, snapshotNow, subscriptions],
  );
  const visibleOrders = useMemo(
    () => orders.filter((order) => statusFilter === "ALL" || order.status === statusFilter),
    [orders, statusFilter],
  );

  const orderColumns: ColumnsType<PaymentOrder> = [
    { title: "Order", dataIndex: "orderCode", fixed: "left", width: 190 },
    { title: "Plan", render: (_, record) => record.plan.name, width: 170 },
    { title: "Amount", render: (_, record) => formatMoney(amount(record), record.currency), width: 150 },
    { title: "Status", render: (_, record) => <Tag color={statusColor(record.status)}>{record.status}</Tag>, width: 150 },
    { title: "SePay reference", dataIndex: "providerReference", width: 190 },
    { title: "Verification", dataIndex: "verificationSummary", width: 260 },
    { title: "Created", render: (_, record) => formatDateTime(record.createdAt), width: 190 },
    { title: "Updated", render: (_, record) => formatDateTime(record.updatedAt), width: 190 },
  ];

  const subscriptionColumns: ColumnsType<AdminSubscription> = [
    { title: "Learner", render: (_, record) => `${record.username} (${record.email})`, width: 260 },
    { title: "Status", render: (_, record) => <Tag color={statusColor(record.status)}>{record.status}</Tag>, width: 140 },
    { title: "Active", render: (_, record) => (record.active ? "Yes" : "No"), width: 100 },
    { title: "Current period start", render: (_, record) => formatDateTime(record.currentPeriodStart), width: 190 },
    { title: "Current period end", render: (_, record) => formatDateTime(record.currentPeriodEnd), width: 190 },
    { title: "Source order", dataIndex: "sourcePaymentOrderId", width: 140 },
  ];

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading payment operations" />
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
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2}>Payment operations</Typography.Title>
          <Typography.Text type="secondary">
            Audit payment orders, revenue health, provider references, and subscription state.
          </Typography.Text>
        </div>

        <Alert
          showIcon
          type="info"
          title="Sensitive payment credentials and bank details are not displayed or stored in this view."
        />

        <Row gutter={[16, 16]}>
          <Col xs={24} md={12} xl={6}>
            <MetricCard icon={<CircleDollarSign size={22} />} title="Successful revenue" value={formatMoney(analytics.grossRevenue)} />
          </Col>
          <Col xs={24} md={12} xl={6}>
            <MetricCard icon={<TrendingUp size={22} />} title="Conversion" value={analytics.completionRate} suffix="%" />
          </Col>
          <Col xs={24} md={12} xl={6}>
            <MetricCard icon={<ReceiptText size={22} />} title="Orders" value={`${analytics.successfulOrders}/${analytics.totalOrders}`} />
          </Col>
          <Col xs={24} md={12} xl={6}>
            <MetricCard icon={<Users size={22} />} title="Active subscriptions" value={analytics.activeSubscriptions} />
          </Col>
        </Row>

        <Row gutter={[16, 16]}>
          <Col xs={24} lg={14}>
            <BarChartCard
              title="Successful revenue trend"
              data={analytics.revenueTrend}
              formatter={(value) => formatMoney(value)}
            />
          </Col>
          <Col xs={24} lg={10}>
            <StatusSummaryCard data={analytics.statusBreakdown} />
          </Col>
          <Col xs={24} lg={14}>
            <BarChartCard
              title="Revenue by plan"
              data={analytics.planRevenue}
              formatter={(value) => formatMoney(value)}
            />
          </Col>
          <Col xs={24} lg={10}>
            <Card title="Admin attention">
              <Space orientation="vertical" size={12} style={{ width: "100%" }}>
                <div className="edify-admin-alert-row">
                  <AlertTriangle size={18} />
                  <span>{analytics.pendingOrders} orders waiting for checkout or verification.</span>
                </div>
                <div className="edify-admin-alert-row">
                  <AlertTriangle size={18} />
                  <span>{analytics.failedOrders} orders cancelled, failed, or expired.</span>
                </div>
                <div className="edify-admin-alert-row">
                  <AlertTriangle size={18} />
                  <span>{analytics.expiringSoon} active subscriptions expire within 7 days.</span>
                </div>
                <Statistic title="Average successful order" value={formatMoney(analytics.averageOrderValue)} />
              </Space>
            </Card>
          </Col>
        </Row>

        <Tabs
          items={[
            {
              key: "orders",
              label: "Orders",
              children: (
                <Space orientation="vertical" size={12} style={{ width: "100%" }}>
                  <Space wrap style={{ justifyContent: "space-between", width: "100%" }}>
                    <Typography.Text type="secondary">
                      Showing {visibleOrders.length} of {orders.length} payment orders.
                    </Typography.Text>
                    <Select<StatusFilter>
                      aria-label="Filter payment orders by status"
                      value={statusFilter}
                      onChange={setStatusFilter}
                      style={{ minWidth: 220 }}
                      options={[
                        { value: "ALL", label: "All statuses" },
                        { value: "SUCCESS", label: "Success" },
                        { value: "PENDING", label: "Pending" },
                        { value: "CHECKOUT_OPENED", label: "Checkout opened" },
                        { value: "FAILED", label: "Failed" },
                        { value: "CANCELLED", label: "Cancelled" },
                        { value: "EXPIRED", label: "Expired" },
                      ]}
                    />
                  </Space>
                  <Table
                    rowKey="id"
                    dataSource={visibleOrders}
                    columns={orderColumns}
                    pagination={{ pageSize: 8 }}
                    scroll={{ x: 1500 }}
                  />
                </Space>
              ),
            },
            {
              key: "subscriptions",
              label: "Subscriptions",
              children: (
                <Table
                  rowKey="userId"
                  dataSource={subscriptions}
                  columns={subscriptionColumns}
                  pagination={{ pageSize: 8 }}
                  scroll={{ x: 1020 }}
                />
              ),
            },
          ]}
        />
      </Space>
    </AppShell>
  );
}
