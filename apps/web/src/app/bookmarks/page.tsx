"use client";

import { useCallback, useEffect, useState } from "react";
import { Button, Space, Tag, Typography } from "antd";
import { BookMarked, Trash2 } from "lucide-react";
import { useRouter } from "next/navigation";

import { ErrorState } from "@/components/feedback/ErrorState";
import { ActionEmptyState } from "@/components/feedback/ActionEmptyState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { getStoredToken } from "@/lib/auth";
import { deleteBookmark, listBookmarks, type Bookmark } from "@/lib/personalization-api";

export default function BookmarksPage() {
  const router = useRouter();
  const [items, setItems] = useState<Bookmark[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    try {
      setItems(await listBookmarks(token));
      setError(null);
    } catch {
      setError("Could not load bookmarks.");
    } finally {
      setLoading(false);
    }
  }, [router]);

  useEffect(() => {
    const timeoutId = window.setTimeout(() => {
      void load();
    }, 0);

    return () => window.clearTimeout(timeoutId);
  }, [load]);

  async function remove(id: number) {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    await deleteBookmark(token, id);
    await load();
  }

  return (
    <AppShell>
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2}>Bookmarks</Typography.Title>
          <Typography.Text type="secondary">Review saved learning content.</Typography.Text>
        </div>
        {error ? <ErrorState title={error} onRetry={() => void load()} /> : null}
        {loading ? (
          <LoadingState label="Loading bookmarks" />
        ) : items.length === 0 ? (
          <ActionEmptyState
            actionHref="/vocabulary"
            actionIcon={<BookMarked size={16} />}
            actionLabel="Browse vocabulary"
            description="Save vocabulary, lessons, and practice content so you can return to them from one place."
            title="No bookmarks saved yet"
          />
        ) : (
          <div className="edify-list-stack">
            {items.map((item) => (
              <div className="edify-list-row" key={item.id}>
                <div>
                  <Space wrap>
                    <Typography.Text strong>{item.title}</Typography.Text>
                    <Tag>{item.contentType}</Tag>
                    <Tag color={item.accessLabel === "PREMIUM" ? "gold" : "green"}>{item.accessLabel}</Tag>
                  </Space>
                  <br />
                  <Typography.Text type="secondary">
                    Saved {new Date(item.createdAt).toLocaleString()}
                  </Typography.Text>
                </div>
                <Button icon={<Trash2 size={16} />} onClick={() => remove(item.id)}>
                  Remove
                </Button>
              </div>
            ))}
          </div>
        )}
      </Space>
    </AppShell>
  );
}
