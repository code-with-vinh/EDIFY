"use client";

import { useEffect, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import { message, Space, Typography } from "antd";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { VocabularyQuizPlayer } from "@/components/vocabulary-quiz/VocabularyQuizPlayer";
import { getStoredToken } from "@/lib/auth";
import {
  getVocabularyQuizSession,
  saveVocabularyQuizAnswer,
  submitVocabularyQuizSession,
  type VocabularyQuizQuestion,
  type VocabularyQuizSession,
} from "@/lib/vocabulary-quiz-api";

export default function VocabularyQuizSessionPage() {
  const router = useRouter();
  const params = useParams<{ sessionId: string }>();
  const sessionId = Number(params.sessionId);
  const [session, setSession] = useState<VocabularyQuizSession | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [messageApi, contextHolder] = message.useMessage();

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    getVocabularyQuizSession(token, sessionId)
      .then((nextSession) => {
        if (nextSession.status === "COMPLETED") {
          router.replace(`/vocabulary/quiz-practice/${sessionId}/result`);
          return;
        }
        setSession(nextSession);
        setError(null);
      })
      .catch(() => setError("Could not load this vocabulary quiz."))
      .finally(() => setLoading(false));
  }, [router, sessionId]);

  async function answer(question: VocabularyQuizQuestion, selectedOptionId: string) {
    if (question.selectedOptionId === selectedOptionId) {
      return;
    }

    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    const previousSession = session;
    setSession((currentSession) =>
      currentSession
        ? {
            ...currentSession,
            questions: currentSession.questions.map((candidate) =>
              candidate.id === question.id
                ? { ...candidate, selectedOptionId, answeredAt: new Date().toISOString() }
                : candidate,
            ),
          }
        : currentSession,
    );
    setSaving(true);
    try {
      setSession(await saveVocabularyQuizAnswer(token, sessionId, question.id, selectedOptionId));
    } catch {
      setSession(previousSession);
      messageApi.error("Could not save this answer.");
    } finally {
      setSaving(false);
    }
  }

  async function submit() {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    setSubmitting(true);
    try {
      const submitted = await submitVocabularyQuizSession(token, sessionId);
      try {
        sessionStorage.setItem(
          `edify-quiz-reward-${sessionId}`,
          JSON.stringify({ xpEarned: submitted.xpEarned ?? 0, nonLaEarned: submitted.nonLaEarned ?? 0 }),
        );
      } catch {
        // sessionStorage may be unavailable; the result page falls back gracefully.
      }
      router.push(`/vocabulary/quiz-practice/${sessionId}/result`);
    } catch {
      messageApi.error("Could not submit this quiz.");
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading vocabulary quiz" />
      </AppShell>
    );
  }

  if (error || !session) {
    return (
      <AppShell>
        <ErrorState title={error ?? "Vocabulary quiz is unavailable."} />
      </AppShell>
    );
  }

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2} style={{ marginBottom: 4 }}>
            Vocabulary quiz
          </Typography.Title>
          <Typography.Text type="secondary">
            {session.actualCount} questions from {session.wordSource.replaceAll("_", " ").toLowerCase()}
          </Typography.Text>
        </div>
        <VocabularyQuizPlayer
          session={session}
          saving={saving}
          submitting={submitting}
          onAnswer={answer}
          onSubmit={submit}
        />
      </Space>
    </AppShell>
  );
}
