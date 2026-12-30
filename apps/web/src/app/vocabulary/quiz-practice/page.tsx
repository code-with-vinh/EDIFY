"use client";

import { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Alert, Space, Typography, message } from "antd";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { VocabularyQuizSetupForm } from "@/components/vocabulary-quiz/VocabularyQuizSetupForm";
import { getStoredToken } from "@/lib/auth";
import {
  createVocabularyQuizSession,
  getVocabularyQuizAvailableCount,
  getVocabularyQuizOptions,
  type VocabularyQuizAvailableCount,
  type VocabularyQuizOptions,
  type VocabularyQuizSettings,
} from "@/lib/vocabulary-quiz-api";

const defaultSettings: VocabularyQuizSettings = {
  direction: "MIXED",
  wordType: "ALL",
  level: "ALL",
  topic: "ALL",
  wordSource: "ALL_ACCESSIBLE_WORDS",
  requestedCount: 10,
};

export default function VocabularyQuizSetupPage() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const [options, setOptions] = useState<VocabularyQuizOptions | null>(null);
  const [availability, setAvailability] = useState<VocabularyQuizAvailableCount | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadingAvailability, setLoadingAvailability] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const normalize = useCallback((values: VocabularyQuizSettings): VocabularyQuizSettings => {
    return {
      ...defaultSettings,
      ...values,
      wordType: values.wordType || "ALL",
      level: values.level || "ALL",
      topic: values.topic || "ALL",
      requestedCount: values.requestedCount ?? 10,
    };
  }, []);

  const loadAvailability = useCallback(
    async (settings: VocabularyQuizSettings) => {
      const token = getStoredToken();
      if (!token) {
        router.replace("/login");
        return;
      }

      setLoadingAvailability(true);
      try {
        setAvailability(await getVocabularyQuizAvailableCount(token, normalize(settings)));
      } catch {
        setAvailability(null);
      } finally {
        setLoadingAvailability(false);
      }
    },
    [normalize, router],
  );

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    Promise.all([getVocabularyQuizOptions(token), getVocabularyQuizAvailableCount(token, defaultSettings)])
      .then(([nextOptions, nextAvailability]) => {
        setOptions(nextOptions);
        setAvailability(nextAvailability);
        setError(null);
      })
      .catch(() => setError("Could not load vocabulary quiz settings. Please sign in again."))
      .finally(() => setLoading(false));
  }, [router]);

  async function submit(values: VocabularyQuizSettings) {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    setSubmitting(true);
    try {
      const session = await createVocabularyQuizSession(token, normalize(values));
      if (session.actualCount < session.requestedCount) {
        messageApi.info(`Only ${session.actualCount} matching words are available. Starting with those.`);
      }
      router.push(`/vocabulary/quiz-practice/${session.id}`);
    } catch {
      messageApi.error("Could not start a vocabulary quiz with those settings.");
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading quiz setup" />
      </AppShell>
    );
  }

  if (error || !options) {
    return (
      <AppShell>
        <ErrorState title={error ?? "Vocabulary quiz setup is unavailable."} />
      </AppShell>
    );
  }

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2} style={{ marginBottom: 4 }}>
            Vocabulary quiz practice
          </Typography.Title>
          <Typography.Text type="secondary">Build a focused quiz from published words you can access.</Typography.Text>
        </div>
        <Alert
          showIcon
          type="info"
          title="Backend-generated questions"
          description="Correct answers stay hidden until you submit the quiz."
        />
        <VocabularyQuizSetupForm
          options={options}
          availability={availability}
          loadingAvailability={loadingAvailability}
          submitting={submitting}
          onValuesChange={loadAvailability}
          onSubmit={submit}
        />
      </Space>
    </AppShell>
  );
}
