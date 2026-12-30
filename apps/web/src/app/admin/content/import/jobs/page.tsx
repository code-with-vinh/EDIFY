"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Button, Space, Table, Tag, Typography } from "antd";
import type { ColumnsType } from "antd/es/table";
import { ArrowRight, FileUp } from "lucide-react";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { canManageDrafts } from "@/lib/admin-content-api";
import { getStoredRoles, getStoredToken } from "@/lib/auth";
import { listImportJobs, type ImportJobSummary } from "@/lib/import-api";

const statusColors: Record<string, string> = {
  PREVIEWED: "gold",
  CONFIRMED: "green",
  PARTIALLY_IMPORTED: "orange",
  FAILED: "red",
  CANCELLED: "default",
};

function toAdminContentType(contentType: string) {
  return contentType.toLowerCase();
}

export default function ImportJobsPage() {
  const router = useRouter();
  const [jobs, setJobs] = useState<ImportJobSummary[]>([]);
  const [allowed, setAllowed] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const timeoutId = window.setTimeout(() => {
      const token = getStoredToken();
      const roles = getStoredRoles();
      if (!token) {
        router.replace("/login");
        return;
      }
      const canManage = canManageDrafts(roles);
      setAllowed(canManage);
      if (!canManage) {
        setLoading(false);
        return;
      }
      listImportJobs(token)
        .then((items) => {
          setJobs(items);
          setError(null);
        })
        .catch(() => setError("Could not load import history."))
        .finally(() => setLoading(false));
    }, 0);

    return () => window.clearTimeout(timeoutId);
  }, [router]);

  const columns: ColumnsType<ImportJobSummary> = [
    { title: "File", dataIndex: "fileName" },
    { title: "Type", dataIndex: "contentType", width: 130 },
    { title: "Status", dataIndex: "status", width: 170, render: (status) => <Tag color={statusColors[status]}>{status}</Tag> },
    { title: "Rows", width: 160, render: (_, job) => `${job.validRows}/${job.totalRows} valid` },
    { title: "Created", dataIndex: "successCount", width: 120 },
    { title: "Failed", dataIndex: "failedCount", width: 120 },
    { title: "Uploaded", dataIndex: "createdAt", width: 220, render: (value) => new Date(value).toLocaleString() },
    {
      title: "Review",
      key: "review",
      width: 170,
      render: (_, job) =>
        job.successCount > 0 ? (
          <Link href={`/admin/content?type=${toAdminContentType(job.contentType)}`}>
            <Button icon={<ArrowRight size={16} />}>Open drafts</Button>
          </Link>
        ) : (
          <Typography.Text type="secondary">No drafts</Typography.Text>
        ),
    },
  ];

  return (
    <AppShell>
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <Space style={{ width: "100%", justifyContent: "space-between" }} wrap>
          <div>
            <Typography.Title level={2} style={{ marginBottom: 4 }}>
              Import history
            </Typography.Title>
            <Typography.Text type="secondary">Review previewed jobs, created drafts, and failed rows.</Typography.Text>
          </div>
          <Link href="/admin/content/import">
            <Button type="primary" icon={<FileUp size={16} />}>New import</Button>
          </Link>
        </Space>

        {!allowed ? <ErrorState title="This page requires STAFF or ADMIN access." /> : null}
        {error ? <ErrorState title={error} /> : null}
        {loading ? <LoadingState label="Loading import jobs" /> : <Table rowKey="id" columns={columns} dataSource={jobs} scroll={{ x: 960 }} />}
      </Space>
    </AppShell>
  );
}
