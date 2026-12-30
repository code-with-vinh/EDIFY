"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { Button, Col, Row, Space, Typography, message } from "antd";
import { ArrowRight, BarChart3, Plus, Sparkles, Coins } from "lucide-react";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { BanhMiIcon } from "@/components/brand/BanhMiIcon";
import { MascotCoach } from "@/components/mascot/MascotCoach";
import { VocabularyQuizResultSummary } from "@/components/vocabulary-quiz/VocabularyQuizResultSummary";
import { VocabularyQuizReviewList } from "@/components/vocabulary-quiz/VocabularyQuizReviewList";
import { VocabularyQuizWrongWordsPanel } from "@/components/vocabulary-quiz/VocabularyQuizWrongWordsPanel";
import { getStoredToken } from "@/lib/auth";
import {
  getVocabularyQuizResult,
  retryWrongVocabularyQuiz,
  type VocabularyQuizResult,
} from "@/lib/vocabulary-quiz-api";
import { showRewardPopup } from "@/lib/reward-trigger";

type QuizReward = { xpEarned: number; nonLaEarned: number };

function readStoredQuizReward(sessionId: number): QuizReward | null {
  if (typeof window === "undefined" || !Number.isFinite(sessionId)) {
    return null;
  }

  const storageKey = `edify-quiz-reward-${sessionId}`;
  try {
    const raw = window.sessionStorage.getItem(storageKey);
    if (!raw) {
      return null;
    }

    const parsed = JSON.parse(raw) as Partial<QuizReward>;
    const reward = {
      xpEarned: parsed.xpEarned ?? 0,
      nonLaEarned: parsed.nonLaEarned ?? 0,
    };
    return reward.xpEarned > 0 || reward.nonLaEarned > 0 ? reward : null;
  } catch {
    return null;
  } finally {
    window.sessionStorage.removeItem(storageKey);
  }
}

export default function VocabularyQuizResultPage() {
  const router = useRouter();
  const params = useParams<{ sessionId: string }>();
  const sessionId = Number(params.sessionId);
  const [result, setResult] = useState<VocabularyQuizResult | null>(null);
  const [reward] = useState<QuizReward | null>(() => readStoredQuizReward(sessionId));
  const [loading, setLoading] = useState(true);
  const [retrying, setRetrying] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [messageApi, contextHolder] = message.useMessage();

  useEffect(() => {
    if (reward) {
      showRewardPopup(reward.xpEarned, reward.nonLaEarned);
    }
  }, [reward]);

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    getVocabularyQuizResult(token, sessionId)
      .then((nextResult) => {
        setResult(nextResult);
        setError(null);
      })
      .catch(() => setError("Could not load this vocabulary quiz result."))
      .finally(() => setLoading(false));
  }, [router, sessionId]);

  async function retryWrong() {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    setRetrying(true);
    try {
      const retry = await retryWrongVocabularyQuiz(token, sessionId, { direction: "MIXED" });
      router.push(`/vocabulary/quiz-practice/${retry.id}`);
    } catch {
      messageApi.warning("Could not create a retry quiz from these words.");
    } finally {
      setRetrying(false);
    }
  }

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading quiz result" />
      </AppShell>
    );
  }

  if (error || !result) {
    return (
      <AppShell>
        <ErrorState title={error ?? "Vocabulary quiz result is unavailable."} />
      </AppShell>
    );
  }

  const score = Math.round(result.session.scorePercent ?? 0);
  const resultCoach =
    score >= 80
      ? {
          title: "Great finish",
          message: `You scored ${score}%. That is strong recall. Keep this rhythm for the next short set.`,
          tone: "celebration" as const,
        }
      : result.wrongWords.length > 0
        ? {
            title: "Good practice",
            message: `You finished the quiz. I found ${result.wrongWords.length} word${result.wrongWords.length === 1 ? "" : "s"} worth reviewing next.`,
            tone: "review" as const,
          }
        : {
            title: "Session complete",
            message: "Your progress is saved. Start another small quiz when you are ready.",
            tone: "success" as const,
          };

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <Row gutter={[16, 16]} align="middle" justify="space-between">
          <Col>
            <Typography.Title level={2} style={{ marginBottom: 4 }}>
              Quiz result
            </Typography.Title>
            <Typography.Text type="secondary">Review answers and choose the next practice step.</Typography.Text>
          </Col>
          <Col>
            <Space wrap>
              <Link href="/vocabulary/quiz-practice">
                <Button icon={<Plus size={16} />}>Another quiz</Button>
              </Link>
              <Link href="/progress">
                <Button type="primary" icon={<BarChart3 size={16} />}>
                  Progress
                </Button>
              </Link>
            </Space>
          </Col>
        </Row>

        {reward ? (
          <div className="edify-quiz-reward-banner" role="status">
            <span className="edify-quiz-reward-title">Rewards earned</span>
            <div className="edify-quiz-reward-chips">
              <span className="edify-quiz-reward-chip edify-quiz-reward-chip--xp">
                <Sparkles size={16} /> +{reward.xpEarned} XP
              </span>
              <span className="edify-quiz-reward-chip edify-quiz-reward-chip--nonla">
                <BanhMiIcon size={24} /> +{reward.nonLaEarned} Bánh Mì
              </span>
            </div>
          </div>
        ) : null}

        <MascotCoach
          className="edify-quiz-result-mascot"
          imageSize={88}
          message={resultCoach.message}
          title={resultCoach.title}
          tone={resultCoach.tone}
          variant="inline"
        />

        <VocabularyQuizResultSummary result={result} />

        <Row gutter={[16, 16]}>
          <Col xs={24} lg={15}>
            <VocabularyQuizReviewList items={result.reviewItems} correctCount={result.session.correctCount} />
          </Col>
          <Col xs={24} lg={9}>
            <Space orientation="vertical" size={16} style={{ width: "100%" }}>
              <VocabularyQuizWrongWordsPanel words={result.wrongWords} retrying={retrying} onRetry={retryWrong} />
              <Link href="/vocabulary">
                <Button block icon={<ArrowRight size={16} />}>
                  Back to vocabulary
                </Button>
              </Link>
            </Space>
          </Col>
        </Row>
      </Space>
    </AppShell>
  );
}
