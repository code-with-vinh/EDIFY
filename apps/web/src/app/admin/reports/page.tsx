"use client";

import { useEffect, useState, type ReactNode } from "react";
import { Card, Col, Row, Segmented, Space, Statistic, Typography } from "antd";
import { CircleDollarSign, ReceiptText, UserPlus, Users } from "lucide-react";
import { useRouter } from "next/navigation";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import {
  getAdminReport,
  type AdminReport,
  type AdminReportPoint,
  type AdminReportRange,
} from "@/lib/admin-reports-api";
import { canAccessAdminRoutes, getStoredToken } from "@/lib/auth";

const rangeOptions = [
  { label: "7 ngày", value: "DAYS_7" },
  { label: "30 ngày", value: "DAYS_30" },
  { label: "12 tháng", value: "MONTHS_12" },
] satisfies { label: string; value: AdminReportRange }[];

const moneyFormatter = new Intl.NumberFormat("vi-VN", {
  style: "currency",
  currency: "VND",
  maximumFractionDigits: 0,
});

function Metric({ icon, title, value }: { icon: ReactNode; title: string; value: ReactNode }) {
  return (
    <Card className="admin-report-metric">
      <span className="admin-report-metric__icon">{icon}</span>
      <Statistic title={title} value={String(value)} />
    </Card>
  );
}

function UserChart({ data }: { data: AdminReportPoint[] }) {
  const width = 760;
  const height = 260;
  const padding = { top: 18, right: 18, bottom: 42, left: 48 };
  const max = Math.max(...data.map((point) => point.totalUsers), 1);
  const x = (index: number) => padding.left + (index * (width - padding.left - padding.right)) / Math.max(data.length - 1, 1);
  const y = (value: number) => padding.top + (1 - value / max) * (height - padding.top - padding.bottom);
  const totalLine = data.map((point, index) => `${index ? "L" : "M"} ${x(index)} ${y(point.totalUsers)}`).join(" ");
  const newLine = data.map((point, index) => `${index ? "L" : "M"} ${x(index)} ${y(point.newUsers)}`).join(" ");
  const area = `${totalLine} L ${x(data.length - 1)} ${height - padding.bottom} L ${padding.left} ${height - padding.bottom} Z`;
  const labelStep = data.length > 12 ? 5 : 1;

  return (
    <div className="admin-report-chart" role="img" aria-label="Biểu đồ tổng người dùng và người dùng mới theo thời gian">
      <svg viewBox={`0 0 ${width} ${height}`} preserveAspectRatio="none">
        {[0, 0.5, 1].map((ratio) => {
          const gridY = y(max * ratio);
          return (
            <g key={ratio}>
              <line className="admin-report-chart__grid" x1={padding.left} x2={width - padding.right} y1={gridY} y2={gridY} />
              <text className="admin-report-chart__axis" x={padding.left - 10} y={gridY + 4} textAnchor="end">{Math.round(max * ratio)}</text>
            </g>
          );
        })}
        <path className="admin-report-user-area" d={area} />
        <path className="admin-report-user-line" d={totalLine} />
        <path className="admin-report-user-line admin-report-user-line--new" d={newLine} />
        {data.map((point, index) => (
          <g key={`${point.label}-${index}`}>
            <circle className="admin-report-user-dot" cx={x(index)} cy={y(point.totalUsers)} r={data.length > 12 ? 2.5 : 4}>
              <title>{`${point.label}: ${point.totalUsers} tổng, ${point.newUsers} mới`}</title>
            </circle>
            {(index % labelStep === 0 || index === data.length - 1) ? (
              <text className="admin-report-chart__axis" x={x(index)} y={height - 16} textAnchor="middle">{point.label}</text>
            ) : null}
          </g>
        ))}
      </svg>
    </div>
  );
}

function RevenueChart({ data }: { data: AdminReportPoint[] }) {
  const max = Math.max(...data.map((point) => point.revenue), 1);

  return (
    <div className="admin-report-bars" role="img" aria-label="Biểu đồ doanh thu theo thời gian">
      {data.map((point, index) => (
        <div className="admin-report-bars__column" key={`${point.label}-${index}`}>
          <span className="admin-report-bars__value">{point.revenue ? moneyFormatter.format(point.revenue) : "0 ₫"}</span>
          <span className="admin-report-bars__track">
            <span className="admin-report-bars__bar" style={{ height: `${Math.max(point.revenue ? 8 : 2, (point.revenue / max) * 100)}%` }} />
          </span>
          <span className="admin-report-bars__label">{point.label}</span>
        </div>
      ))}
    </div>
  );
}

export default function AdminReportsPage() {
  const router = useRouter();
  const [range, setRange] = useState<AdminReportRange>("DAYS_30");
  const [report, setReport] = useState<AdminReport | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const token = getStoredToken();
    if (!token || !canAccessAdminRoutes()) {
      router.replace("/login");
      return;
    }

    let active = true;
    getAdminReport(token, range)
      .then((response) => {
        if (active) setReport(response);
      })
      .catch(() => {
        if (active) setError("Không thể tải dữ liệu báo cáo.");
      });

    return () => { active = false; };
  }, [range, router]);

  const loading = report === null && error === null;

  function changeRange(nextRange: AdminReportRange) {
    setReport(null);
    setError(null);
    setRange(nextRange);
  }

  return (
    <AppShell contentClassName="admin-report-page">
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div className="admin-report-heading">
          <div>
            <Typography.Title level={2}>Báo cáo tổng quan</Typography.Title>
            <Typography.Text type="secondary">Theo dõi tăng trưởng người dùng và doanh thu.</Typography.Text>
          </div>
          <Segmented<AdminReportRange>
            aria-label="Chọn khoảng thời gian báo cáo"
            options={rangeOptions}
            value={range}
            onChange={changeRange}
          />
        </div>

        {loading ? <LoadingState label="Đang tải báo cáo" /> : null}
        {!loading && error ? <ErrorState title={error} /> : null}
        {!loading && report ? (
          <>
            <Row gutter={[16, 16]}>
              <Col xs={24} sm={12} xl={6}><Metric icon={<Users size={22} />} title="Tổng người dùng" value={report.totalUsers} /></Col>
              <Col xs={24} sm={12} xl={6}><Metric icon={<UserPlus size={22} />} title="Người dùng mới" value={report.newUsers} /></Col>
              <Col xs={24} sm={12} xl={6}><Metric icon={<CircleDollarSign size={22} />} title="Tổng doanh thu" value={moneyFormatter.format(report.totalRevenue)} /></Col>
              <Col xs={24} sm={12} xl={6}><Metric icon={<ReceiptText size={22} />} title="Đơn hàng thành công" value={report.successfulOrders} /></Col>
            </Row>
            <Card
              title="Tăng trưởng người dùng"
              className="admin-report-panel"
              extra={<span className="admin-report-legend"><i /> Tổng người dùng <i className="is-new" /> Người dùng mới</span>}
            ><UserChart data={report.series} /></Card>
            <Card title="Doanh thu theo thời gian" className="admin-report-panel"><RevenueChart data={report.series} /></Card>
          </>
        ) : null}
      </Space>
    </AppShell>
  );
}
