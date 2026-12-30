"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Button, Drawer, message, Space, Table, Tag, Typography } from "antd";
import type { ColumnsType } from "antd/es/table";
import { Archive, CheckCircle2, PackagePlus, Plus, Pencil } from "lucide-react";

import { AvatarItemForm } from "@/components/avatar/AvatarItemForm";
import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { getStoredRoles, getStoredToken } from "@/lib/auth";
import {
  activateAvatarItem,
  archiveAvatarItem,
  createStaffAvatarItem,
  listStaffAvatarItems,
  updateStaffAvatarItem,
  type AvatarItem,
  type AvatarCategory,
  type AvatarItemSubmission,
} from "@/lib/avatar-api";

export default function AvatarItemManagementPage() {
  const router = useRouter();
  const [items, setItems] = useState<AvatarItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [editing, setEditing] = useState<AvatarItem | null>(null);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [defaultCategory, setDefaultCategory] = useState<AvatarCategory | undefined>();
  const [error, setError] = useState<string | null>(null);
  const [messageApi, contextHolder] = message.useMessage();
  const canAdmin = getStoredRoles().includes("ADMIN");

  async function load() {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    setItems(await listStaffAvatarItems(token));
  }

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    listStaffAvatarItems(token)
      .then(setItems)
      .catch(() => setError("Could not load avatar items."))
      .finally(() => setLoading(false));
  }, [router]);

  async function save(input: AvatarItemSubmission) {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    setSubmitting(true);
    try {
      if (editing) {
        await updateStaffAvatarItem(token, editing.id, input);
      } else {
        await createStaffAvatarItem(token, input);
      }
      await load();
      setDrawerOpen(false);
      setEditing(null);
      messageApi.success("Avatar item saved");
    } catch {
      messageApi.error("Could not save avatar item.");
    } finally {
      setSubmitting(false);
    }
  }

  async function transition(id: number, action: "activate" | "archive") {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    try {
      if (action === "activate") {
        await activateAvatarItem(token, id);
      } else {
        await archiveAvatarItem(token, id);
      }
      await load();
    } catch {
      messageApi.error("Could not update item status.");
    }
  }

  const columns: ColumnsType<AvatarItem> = [
    {
      title: "Image",
      dataIndex: "previewUrl",
      render: (value: string | null, item) => (
        <img
          alt={item.name}
          src={value ?? item.assetUrl}
          style={{ width: 48, height: 48, objectFit: "contain" }}
        />
      ),
    },
    { title: "Name", dataIndex: "name" },
    { title: "Category", dataIndex: "category" },
    {
      title: "Collection",
      dataIndex: "collection",
      render: (value: AvatarItem["collection"]) => (value === "WORLD_CUP" ? <Tag color="gold">🏆 World Cup</Tag> : "—"),
    },
    { title: "Rarity", dataIndex: "rarity" },
    { title: "Price", dataIndex: "price", render: (value: number) => `${value} Bánh Mì` },
    { title: "Status", dataIndex: "status", render: (value: AvatarItem["status"]) => <Tag>{value}</Tag> },
    {
      title: "Actions",
      render: (_, item) => (
        <Space wrap>
          <Button
            size="small"
            icon={<Pencil size={14} />}
            disabled={item.status === "ARCHIVED"}
            onClick={() => {
              setEditing(item);
              setDefaultCategory(undefined);
              setDrawerOpen(true);
            }}
          >
            Edit
          </Button>
          {canAdmin ? (
            <>
              <Button size="small" icon={<CheckCircle2 size={14} />} onClick={() => void transition(item.id, "activate")}>
                Activate
              </Button>
              <Button size="small" danger icon={<Archive size={14} />} onClick={() => void transition(item.id, "archive")}>
                Archive
              </Button>
            </>
          ) : null}
        </Space>
      ),
    },
  ];

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading avatar items" />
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
      {contextHolder}
      <Space orientation="vertical" size={18} style={{ width: "100%" }}>
        <div className="edify-avatar-header">
          <div>
            <Typography.Title level={2} style={{ marginBottom: 4 }}>
              Avatar item management
            </Typography.Title>
            <Typography.Text type="secondary">Staff create draft items. Admins activate or archive them.</Typography.Text>
          </div>
          <Space wrap>
            <Button
              icon={<PackagePlus size={16} />}
              onClick={() => {
                setEditing(null);
                setDefaultCategory("SET");
                setDrawerOpen(true);
              }}
            >
              Import set
            </Button>
            <Button
              type="primary"
              icon={<Plus size={16} />}
              onClick={() => {
                setEditing(null);
                setDefaultCategory(undefined);
                setDrawerOpen(true);
              }}
            >
              New item
            </Button>
          </Space>
        </div>
        <Table rowKey="id" columns={columns} dataSource={items} pagination={{ pageSize: 10 }} />
      </Space>
      <Drawer
        title={editing ? "Edit avatar item" : defaultCategory === "SET" ? "Import outfit set" : "Create avatar item"}
        open={drawerOpen}
        onClose={() => {
          setDrawerOpen(false);
          setDefaultCategory(undefined);
        }}
        size={560}
        destroyOnClose
      >
        <AvatarItemForm
          initial={editing}
          defaultCategory={defaultCategory}
          submitting={submitting}
          onSubmit={save}
        />
      </Drawer>
    </AppShell>
  );
}
