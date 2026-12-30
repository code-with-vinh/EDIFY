"use client";

import { useEffect, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import { message, Space, Typography } from "antd";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { FlashcardSessionPlayer } from "@/components/vocabulary/FlashcardSessionPlayer";
import { getStoredToken } from "@/lib/auth";
import {
  completeVocabularySession,
  flipVocabularySessionItem,
  getVocabularySession,
  respondVocabularySessionItem,
  type NewFlashcardResponse,
  type VocabularySession,
} from "@/lib/vocabulary-api";
import { showRewardPopup } from "@/lib/reward-trigger";

export default function VocabularySessionPage() {
  const router = useRouter();
  const params = useParams<{ id: string }>();
  const sessionId = Number(params.id);
  const [session, setSession] = useState<VocabularySession | null>(null);
  const [loading, setLoading] = useState(true);
  const [responding, setResponding] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [messageApi, contextHolder] = message.useMessage();

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    getVocabularySession(token, sessionId)
      .then(setSession)
      .catch(() => setError("Could not load this flashcard session."))
      .finally(() => setLoading(false));
  }, [router, sessionId]);

  async function withToken(action: (token: string) => Promise<void>) {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    await action(token);
  }

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading flashcards" />
      </AppShell>
    );
  }

  if (error || !session) {
    return (
      <AppShell>
        <ErrorState title={error ?? "Session unavailable."} />
      </AppShell>
    );
  }

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2} style={{ marginBottom: 4 }}>
            Flashcard session
          </Typography.Title>
          <Typography.Text type="secondary">
            {session.actualWordCount} words selected{session.reviewMode ? " for review" : ""}
          </Typography.Text>
        </div>
        <FlashcardSessionPlayer
          session={session}
          responding={responding}
          onFlip={(itemId) => {
            void withToken(async (token) => setSession(await flipVocabularySessionItem(token, session.id, itemId)));
          }}
          onRespond={async (itemId, response: NewFlashcardResponse) => {
            setResponding(true);
            try {
              await withToken(async (token) => {
                setSession(await respondVocabularySessionItem(token, session.id, itemId, response));
              });
              return true;
            } catch {
              messageApi.error("Could not save this response.");
              return false;
            } finally {
              setResponding(false);
            }
          }}
          onComplete={() => {
            void withToken(async (token) => {
              const res = await completeVocabularySession(token, session.id);
              if (res && (res.xpEarned !== undefined || res.nonLaEarned !== undefined)) {
                showRewardPopup(res.xpEarned ?? 0, res.nonLaEarned ?? 0);
              } else {
                messageApi.success("Session completed");
              }
              router.push("/vocabulary");
            }).catch(() => messageApi.error("Could not complete this session."));
          }}
        />
      </Space>
    </AppShell>
  );
}
