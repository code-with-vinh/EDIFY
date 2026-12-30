import { apiRequest } from "./api";

export type AdminReportRange = "DAYS_7" | "DAYS_30" | "MONTHS_12";

export type AdminReportPoint = {
  label: string;
  totalUsers: number;
  newUsers: number;
  revenue: number;
};

export type AdminReport = {
  range: AdminReportRange;
  generatedAt: string;
  totalUsers: number;
  newUsers: number;
  totalRevenue: number;
  successfulOrders: number;
  series: AdminReportPoint[];
};

export function getAdminReport(token: string, range: AdminReportRange) {
  return apiRequest<AdminReport>(`/api/v1/admin/reports/overview?range=${range}`, { token });
}
