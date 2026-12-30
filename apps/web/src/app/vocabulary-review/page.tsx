"use client";

import { useCallback, useEffect, useState } from "react";
import { Button, Space, Tag, Typography } from "antd";
import { ListChecks } from "lucide-react";
import { useRouter } from "next/navigation";

import { ErrorState } from "@/components/feedback/ErrorState";
import { ActionEmptyState } from "@/components/feedback/ActionEmptyState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { getStoredToken } from "@/lib/auth";
import {
  listVocabularyReview,
  recordVocabularyReview,
  type VocabularyReviewItem,
} from "@/lib/personalization-api";

export default function VocabularyReviewPage() {
  const router = useRouter();
  const [items, setItems] = useState<VocabularyReviewItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    try {
      setItems(await listVocabularyReview(token));
      setError(null);
    } catch {
      setError("Could not load vocabulary review.");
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

  async function record(id: number, result: "REMEMBERED" | "MISSED") {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    await recordVocabularyReview(token, id, result);
    await load();
  }

  return (
    <AppShell>
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2}>Vocabulary review</Typography.Title>
          <Typography.Text type="secondary">Review due words and update the next review date.</Typography.Text>
        </div>
        {error ? <ErrorState title={error} onRetry={() => void load()} /> : null}
        {loading ? (
          <LoadingState label="Loading review queue" />
        ) : items.length === 0 ? (
          <ActionEmptyState
            actionHref="/vocabulary/quiz-practice"
            actionIcon={<ListChecks size={16} />}
            actionLabel="Practice quiz"
            description="You are caught up. Start a short quiz to keep mastery fresh and create the next review signals."
            title="No vocabulary due for review"
          />
        ) : (
          <div className="edify-list-stack">
            {items.map((item) => (
              <div className="edify-list-row" key={item.id}>
                <div>
                  <Space wrap>
                    <Typography.Text strong>{item.word}</Typography.Text>
                    <Tag>{item.dueDate}</Tag>
                  </Space>
                  <br />
                  <Typography.Text type="secondary">{item.meaning}</Typography.Text>
                </div>
                <Space wrap>
                  <Button onClick={() => record(item.id, "MISSED")}>Missed</Button>
                  <Button type="primary" onClick={() => record(item.id, "REMEMBERED")}>Remembered</Button>
                </Space>
              </div>
            ))}
          </div>
        )}
      </Space>
    </AppShell>
  );
}
