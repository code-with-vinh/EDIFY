"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { ArrowRight, BookOpen, Crown, ListChecks, RotateCcw } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Button, Card, Col, Progress, Row, Space, Statistic, Typography } from "antd";

import { ProgressOverview } from "@/components/dashboard/ProgressOverview";
import { ActionEmptyState } from "@/components/feedback/ActionEmptyState";
import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { getStoredToken } from "@/lib/auth";
import { getMyProgress, type ModuleType, type ProgressSummary } from "@/lib/progress-api";
import { getRankingSummary, type RankingSummary } from "@/lib/ranking-api";

const moduleLabels: Record<ModuleType, { label: string; href: string }> = {
  VOCABULARY: { label: "Vocabulary", href: "/vocabulary" },
  GRAMMAR: { label: "Grammar", href: "/grammar" },
  LISTENING: { label: "Listening", href: "/listening" },
  READING: { label: "Reading", href: "/reading" },
  QUIZ: { label: "Quiz", href: "/quiz" },
};

const moduleOrder = Object.keys(moduleLabels) as ModuleType[];

function normalizePercent(value: number | undefined) {
  if (!Number.isFinite(value)) {
    return 0;
  }

  return Math.max(0, Math.min(100, Math.round(value ?? 0)));
}

export default function ProgressPage() {
  const router = useRouter();
  const [progress, setProgress] = useState<ProgressSummary | null>(null);
  const [ranking, setRanking] = useState<RankingSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadProgress = useCallback(() => {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    setLoading(true);
    Promise.all([getMyProgress(token), getRankingSummary(token)])
      .then(([summary, rankingSummary]) => {
        setProgress(summary);
        setRanking(rankingSummary);
        setError(null);
      })
      .catch(() => {
        setError("Could not load your progress. Please sign in again.");
      })
      .finally(() => {
        setLoading(false);
      });
  }, [router]);

  useEffect(() => {
    const timeoutId = window.setTimeout(loadProgress, 0);
    return () => window.clearTimeout(timeoutId);
  }, [loadProgress]);

  const moduleRows = useMemo(() => {
    if (!progress) {
      return [];
    }

    return moduleOrder.map((module) => ({
      module,
      ...moduleLabels[module],
      percent: normalizePercent(progress.moduleCompletion[module]),
      completed: progress.completedLessonsByModule[module] ?? 0,
    }));
  }, [progress]);

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading progress" />
      </AppShell>
    );
  }

  if (error || !progress) {
    return (
      <AppShell>
        <ErrorState
          title={error ?? "Progress is unavailable."}
          description="We could not refresh your learning history. Check your connection or try again."
          onRetry={loadProgress}
        />
      </AppShell>
    );
  }

  return (
    <AppShell>
      <Space orientation="vertical" size={24} style={{ width: "100%" }}>
        <Row gutter={[16, 16]} align="middle" justify="space-between">
          <Col>
            <Typography.Title level={2} style={{ marginBottom: 4 }}>
              Progress
            </Typography.Title>
            <Typography.Text type="secondary">
              Review completion, quiz attempts, and the next learning action from one place.
            </Typography.Text>
          </Col>
          <Col>
            <div className="edify-progress-actions">
              <Link href="/vocabulary/quiz-practice">
                <Button icon={<ListChecks size={16} />}>Vocabulary quiz</Button>
              </Link>
              <Link href="/vocabulary-review">
                <Button icon={<RotateCcw size={16} />}>Review queue</Button>
              </Link>
              <Link href="/subscription">
                <Button type="primary" icon={<Crown size={16} />}>
                  Premium
                </Button>
              </Link>
            </div>
          </Col>
        </Row>

        <ProgressOverview progress={progress} />

        <Row gutter={[16, 16]} align="top">
          <Col xs={24} lg={15}>
            <Space orientation="vertical" size={16} style={{ width: "100%" }}>
              <Card title="Vocabulary mastery">
                <Row gutter={[12, 12]}>
                  <Col xs={12} md={8}>
                    <Statistic title="Studied" value={progress.vocabulary.studiedWords} />
                  </Col>
                  <Col xs={12} md={8}>
                    <Statistic title="Mastered" value={progress.vocabulary.masteredWords} />
                  </Col>
                  <Col xs={12} md={8}>
                    <Statistic title="Needs review" value={progress.vocabulary.needsReviewWords} />
                  </Col>
                  <Col xs={12} md={8}>
                    <Statistic title="Hard words" value={progress.vocabulary.hardWords} />
                  </Col>
                  <Col xs={12} md={8}>
                    <Statistic title="Bookmarked" value={progress.vocabulary.bookmarkedWords} />
                  </Col>
                  <Col xs={12} md={8}>
                    <Statistic title="Review queue" value={progress.vocabulary.reviewQueueCount} />
                  </Col>
                </Row>
                <Progress
                  percent={normalizePercent(progress.vocabulary.masteryPercentage)}
                  strokeColor="#788417"
                  railColor="#ebe6d6"
                  style={{ marginTop: 16 }}
                />
              </Card>

              <Card title="Module completion">
                <Space orientation="vertical" size={18} style={{ width: "100%" }}>
                  {moduleRows.map((row) => (
                    <div className="edify-progress-row" key={row.module}>
                      <div>
                        <Typography.Text strong>{row.label}</Typography.Text>
                        <br />
                        <Typography.Text type="secondary">
                          {row.completed} completed lesson{row.completed === 1 ? "" : "s"}
                        </Typography.Text>
                      </div>
                      <Progress percent={row.percent} strokeColor="#788417" railColor="#ebe6d6" />
                      <div>
                        <Link href={row.href}>
                          <Button block icon={<ArrowRight size={16} />}>
                            Open
                          </Button>
                        </Link>
                      </div>
                    </div>
                  ))}
                </Space>
              </Card>
            </Space>
          </Col>
          <Col xs={24} lg={9}>
            <Space orientation="vertical" size={16} style={{ width: "100%" }}>
              <Card title="Ranking summary">
                <Row gutter={[12, 12]}>
                  <Col xs={12}>
                    <Statistic title="Total XP" value={ranking?.totalEarnedNonLa ?? ranking?.totalPoints ?? 0} />
                  </Col>
                  <Col xs={12}>
                    <Statistic title="Friends" value={ranking?.friendCount ?? 0} />
                  </Col>
                  <Col xs={12}>
                    <Statistic title="Best daily" value={ranking?.dailyBestRank ? `#${ranking.dailyBestRank}` : "Unranked"} />
                  </Col>
                  <Col xs={12}>
                    <Statistic title="Best weekly" value={ranking?.weeklyBestRank ? `#${ranking.weeklyBestRank}` : "Unranked"} />
                  </Col>
                </Row>
              </Card>
              <Card title="Last activity">
                {progress.lastActivities.length ? (
                  <Space orientation="vertical" size={10} style={{ width: "100%" }}>
                    {progress.lastActivities.slice(0, 5).map((activity) => (
                      <Typography.Text key={activity.id}>
                        {activity.summary || activity.activityType}{" "}
                        <Typography.Text type="secondary">
                          {new Intl.DateTimeFormat("en", { dateStyle: "medium", timeStyle: "short" }).format(
                            new Date(activity.createdAt),
                          )}
                        </Typography.Text>
                      </Typography.Text>
                    ))}
                  </Space>
                ) : (
                  <ActionEmptyState
                    actionHref="/vocabulary"
                    actionIcon={<BookOpen size={16} />}
                    actionLabel="Start learning"
                    description="Completed lessons, quizzes, and review sessions will appear here."
                    title="No activity yet"
                  />
                )}
              </Card>

              <Card title="Recent quiz scores">
                {[...progress.recentVocabularyQuizAttempts, ...progress.recentScores].length ? (
                  <Space orientation="vertical" size={12} style={{ width: "100%" }}>
                    {[...progress.recentVocabularyQuizAttempts, ...progress.recentScores].map((attempt) => {
                      const targetTitle = "targetTitle" in attempt ? (attempt.targetTitle as string | null) : null;
                      const scoreModule = "module" in attempt ? attempt.module : "QUIZ";
                      return (
                        <div className="edify-score-row" key={`${scoreModule}-${attempt.attemptId}`}>
                          <div>
                            <Typography.Text strong>
                              {targetTitle || `${Math.round(attempt.scorePercent)}% score`}
                            </Typography.Text>
                            <br />
                            <Typography.Text type="secondary">
                              {attempt.correctAnswers}/{attempt.totalQuestions} correct answers
                            </Typography.Text>
                          </div>
                          <Statistic value={Math.round(attempt.scorePercent)} suffix="%" />
                        </div>
                      );
                    })}
                  </Space>
                ) : (
                  <ActionEmptyState
                    actionHref="/vocabulary/quiz-practice"
                    actionIcon={<ListChecks size={16} />}
                    actionLabel="Take a quiz"
                    description="Quiz scores and answer accuracy will appear here after submission."
                    title="No quiz attempts yet"
                  />
                )}
              </Card>
            </Space>
          </Col>
        </Row>
      </Space>
    </AppShell>
  );
}
