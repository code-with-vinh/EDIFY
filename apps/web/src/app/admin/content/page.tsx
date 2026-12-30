"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { Button, Drawer, Empty, message, Select, Space, Table, Tabs, Tag, Typography } from "antd";
import type { ColumnsType } from "antd/es/table";
import { Edit3, Plus, UploadCloud } from "lucide-react";

import { ContentActions } from "@/components/admin/ContentActions";
import { ContentEditor } from "@/components/admin/ContentEditor";
import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import {
  archiveContent,
  canManageDrafts,
  createAdminContent,
  getAdminContent,
  publishAllContent,
  publishContent,
  updateAdminContent,
  type AdminContentItem,
  type AdminContentPayload,
  type AdminContentType,
  type PublishStatus,
} from "@/lib/admin-content-api";
import { getStoredRoles, getStoredToken, type RoleCode } from "@/lib/auth";

const contentTypes: { key: AdminContentType; label: string }[] = [
  { key: "vocabulary", label: "Vocabulary" },
  { key: "grammar", label: "Grammar" },
  { key: "listening", label: "Listening" },
  { key: "reading", label: "Reading" },
  { key: "quiz", label: "Quiz" },
];
const contentTypeKeys = contentTypes.map((item) => item.key);

const statusColors: Record<PublishStatus, string> = {
  DRAFT: "gold",
  PUBLISHED: "green",
  ARCHIVED: "default",
};

const accessColors: Record<string, string> = {
  FREE: "green",
  PREMIUM: "purple",
};

type StatusFilter = "ALL" | PublishStatus;

function displayTitle(item: AdminContentItem) {
  if (item.word) {
    return item.lessonTitle ? `${item.lessonTitle}: ${item.word}` : item.word;
  }

  return item.title ?? `Content #${item.id}`;
}

export default function AdminContentPage() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const [token, setToken] = useState<string | null>(null);
  const [roles, setRoles] = useState<RoleCode[]>([]);
  const [activeType, setActiveType] = useState<AdminContentType>("vocabulary");
  const [statusFilter, setStatusFilter] = useState<StatusFilter>("DRAFT");
  const [items, setItems] = useState<AdminContentItem[]>([]);
  const [selectedItem, setSelectedItem] = useState<AdminContentItem | null>(null);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [actionId, setActionId] = useState<number | null>(null);
  const [publishingAll, setPublishingAll] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const allowed = useMemo(() => canManageDrafts(roles), [roles]);
  const isStaff = roles.includes("STAFF");
  const isAdmin = roles.includes("ADMIN");
  const filteredItems = useMemo(
    () => (statusFilter === "ALL" ? items : items.filter((item) => item.publishStatus === statusFilter)),
    [items, statusFilter],
  );

  const loadContent = useCallback(
    async (type: AdminContentType, authToken: string) => {
      try {
        setLoading(true);
        const response = await getAdminContent(authToken, type);
        setItems(response);
        setError(null);
      } catch {
        setError("Could not load admin content. Please check your role and sign in again.");
      } finally {
        setLoading(false);
      }
    },
    [],
  );

  useEffect(() => {
    const timeoutId = window.setTimeout(() => {
      const storedToken = getStoredToken();
      const storedRoles = getStoredRoles();
      const requestedType = new URLSearchParams(window.location.search).get("type") as AdminContentType | null;

      if (!storedToken) {
        router.replace("/login");
        return;
      }

      if (requestedType && contentTypeKeys.includes(requestedType) && requestedType !== activeType) {
        setActiveType(requestedType);
        return;
      }

      setToken(storedToken);
      setRoles(storedRoles);

      if (!canManageDrafts(storedRoles)) {
        setLoading(false);
        return;
      }

      loadContent(activeType, storedToken);
    }, 0);

    return () => window.clearTimeout(timeoutId);
  }, [activeType, loadContent, router]);

  async function saveContent(payload: AdminContentPayload) {
    if (!token) {
      router.replace("/login");
      return;
    }

    setSaving(true);
    try {
      if (selectedItem) {
        await updateAdminContent(token, activeType, selectedItem.id, payload);
        messageApi.success("Draft updated");
      } else {
        await createAdminContent(token, activeType, payload);
        messageApi.success("Draft created");
      }
      setDrawerOpen(false);
      setSelectedItem(null);
      await loadContent(activeType, token);
    } catch {
      messageApi.error("Could not save draft. Check required fields and draft status.");
    } finally {
      setSaving(false);
    }
  }

  async function publishItem(item: AdminContentItem) {
    if (!token) {
      router.replace("/login");
      return;
    }

    setActionId(item.id);
    try {
      await publishContent(token, activeType, item.id);
      messageApi.success("Content published");
      await loadContent(activeType, token);
    } catch {
      messageApi.error("Could not publish content. Only valid draft content can be published.");
    } finally {
      setActionId(null);
    }
  }

  async function publishAllDrafts() {
    if (!token) {
      router.replace("/login");
      return;
    }

    setPublishingAll(true);
    try {
      const response = await publishAllContent(token, activeType);
      messageApi.success(`${response.publishedCount} valid drafts published. ${response.deletedInvalidCount} invalid drafts deleted.`);
      await loadContent(activeType, token);
    } catch {
      messageApi.error("Could not publish valid drafts. Please try again.");
    } finally {
      setPublishingAll(false);
    }
  }

  async function archiveItem(item: AdminContentItem) {
    if (!token) {
      router.replace("/login");
      return;
    }

    setActionId(item.id);
    try {
      await archiveContent(token, activeType, item.id);
      messageApi.success("Content archived");
      await loadContent(activeType, token);
    } catch {
      messageApi.error("Could not archive content.");
    } finally {
      setActionId(null);
    }
  }

  const columns: ColumnsType<AdminContentItem> = [
    {
      title: "Content",
      dataIndex: "title",
      render: (_, item) => (
        <Space orientation="vertical" size={2}>
          <Typography.Text strong>{displayTitle(item)}</Typography.Text>
          <Typography.Text type="secondary">
            {[item.level, item.topic, item.skill].filter(Boolean).join(" | ") || "No metadata"}
          </Typography.Text>
          <Tag color={accessColors[item.accessLabel ?? "FREE"]}>{item.accessLabel ?? "FREE"}</Tag>
        </Space>
      ),
    },
    {
      title: "Status",
      dataIndex: "publishStatus",
      width: 140,
      render: (status: PublishStatus) => <Tag color={statusColors[status]}>{status}</Tag>,
    },
    {
      title: "Questions",
      dataIndex: "questions",
      width: 120,
      render: (questions?: AdminContentItem["questions"]) => questions?.length ?? 0,
    },
    {
      title: "Actions",
      key: "actions",
      width: 320,
      render: (_, item) => (
        <Space orientation="vertical" size={10}>
          <Button
            icon={<Edit3 size={16} />}
            disabled={item.publishStatus !== "DRAFT"}
            onClick={() => {
              setSelectedItem(item);
              setDrawerOpen(true);
            }}
          >
            Edit draft
          </Button>
          <ContentActions
            roles={roles}
            status={item.publishStatus}
            publishing={actionId === item.id && item.publishStatus === "DRAFT"}
            archiving={actionId === item.id && item.publishStatus !== "DRAFT"}
            onPublish={() => publishItem(item)}
            onArchive={() => archiveItem(item)}
          />
        </Space>
      ),
    },
  ];

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <Space style={{ justifyContent: "space-between", width: "100%" }} wrap>
          <div>
            <Typography.Title level={2} style={{ marginBottom: 4 }}>
              {isAdmin ? "Pending review" : "Draft workspace"}
            </Typography.Title>
            <Typography.Text type="secondary">
              {isAdmin
                ? "Review DRAFT content created by STAFF, then publish approved lessons or archive retired content."
                : "Import files, fix draft content, and leave DRAFT items ready for ADMIN approval."}
            </Typography.Text>
          </div>
          {isStaff ? (
            <Button
              type="primary"
              icon={<Plus size={16} />}
              disabled={!allowed}
              onClick={() => {
                setSelectedItem(null);
                setDrawerOpen(true);
              }}
            >
              New draft
            </Button>
          ) : null}
          {isAdmin ? (
            <Button
              type="primary"
              icon={<UploadCloud size={16} />}
              loading={publishingAll}
              disabled={filteredItems.length === 0 || statusFilter !== "DRAFT"}
              onClick={publishAllDrafts}
            >
              Publish valid drafts
            </Button>
          ) : null}
        </Space>

        {!allowed ? (
          <ErrorState title="This page requires STAFF or ADMIN access." />
        ) : (
          <>
            <Tabs
              activeKey={activeType}
              onChange={(key) => setActiveType(key as AdminContentType)}
              items={contentTypes.map((item) => ({ key: item.key, label: item.label }))}
            />
            <Space wrap>
              <Typography.Text type="secondary">Status</Typography.Text>
              <Select
                value={statusFilter}
                style={{ width: 180 }}
                onChange={setStatusFilter}
                options={[
                  { value: "DRAFT", label: "Pending review" },
                  { value: "PUBLISHED", label: "Published" },
                  { value: "ARCHIVED", label: "Archived" },
                  { value: "ALL", label: "All content" },
                ]}
              />
            </Space>
            {error ? <ErrorState title={error} /> : null}
            {loading ? (
              <LoadingState label="Loading content" />
            ) : filteredItems.length === 0 ? (
              <Empty description="No content matches this module and status" />
            ) : (
              <Table rowKey="id" columns={columns} dataSource={filteredItems} pagination={{ pageSize: 8 }} scroll={{ x: 900 }} />
            )}
          </>
        )}
      </Space>

      <Drawer
        title={selectedItem ? "Edit draft" : "Create draft"}
        open={drawerOpen}
        onClose={() => {
          setDrawerOpen(false);
          setSelectedItem(null);
        }}
        size="large"
        destroyOnHidden
      >
        <ContentEditor
          key={`${activeType}-${selectedItem?.id ?? "new"}`}
          contentType={activeType}
          initialItem={selectedItem}
          submitting={saving}
          onSubmit={saveContent}
        />
      </Drawer>
    </AppShell>
  );
}
