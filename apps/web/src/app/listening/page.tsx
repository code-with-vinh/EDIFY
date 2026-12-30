"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Alert, Button, Card, message, Space, Tag, Typography } from "antd";
import { Lock } from "lucide-react";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { MascotCoach } from "@/components/mascot/MascotCoach";
import { QuestionSet, type SelectedAnswers } from "@/components/practice/QuestionSet";
import { getStoredToken } from "@/lib/auth";
import { getCurrentSubscription } from "@/lib/subscription-api";
import { createBookmark } from "@/lib/personalization-api";
import {
  getListeningLesson,
  getPracticeLessons,
  submitPracticeAttempt,
  type AttemptResponse,
  type LessonSummary,
  type ListeningLesson,
} from "@/lib/practice-api";
import { showRewardPopup } from "@/lib/reward-trigger";

export default function ListeningPage() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const [lessons, setLessons] = useState<LessonSummary[]>([]);
  const [selectedLesson, setSelectedLesson] = useState<ListeningLesson | null>(null);
  const [premiumActive, setPremiumActive] = useState(false);
  const [answers, setAnswers] = useState<SelectedAnswers>({});
  const [result, setResult] = useState<AttemptResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    Promise.all([getPracticeLessons(token, "listening"), getCurrentSubscription(token).catch(() => null)])
      .then(([items, subscription]) => {
        const active = Boolean(subscription?.active);
        setPremiumActive(active);
        setLessons(items);
        const firstAvailable = items.find((item) => item.accessLabel !== "PREMIUM" || active);
        if (firstAvailable) {
          return getListeningLesson(token, firstAvailable.id);
        }
        return null;
      })
      .then((detail) => setSelectedLesson(detail))
      .catch(() => setError("Could not load listening practice. Please sign in again."))
      .finally(() => setLoading(false));
  }, [router]);

  async function selectLesson(lesson: LessonSummary) {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    if (lesson.accessLabel === "PREMIUM" && !premiumActive) {
      setSelectedLesson(null);
      setError("This Premium listening lesson is locked until your subscription is active.");
      return;
    }

    try {
      setSelectedLesson(await getListeningLesson(token, lesson.id));
      setAnswers({});
      setResult(null);
      setError(null);
    } catch {
      setError("Could not open this listening lesson.");
    }
  }

  async function submit() {
    const token = getStoredToken();

    if (!token || !selectedLesson) {
      router.replace("/login");
      return;
    }

    setSubmitting(true);
    try {
      const response = await submitPracticeAttempt(
        token,
        "listening",
        selectedLesson.id,
        Object.entries(answers).map(([questionId, answerOptionId]) => ({
          questionId: Number(questionId),
          answerOptionId,
        })),
      );
      const [updatedLessons, updatedLesson] = await Promise.all([
        getPracticeLessons(token, "listening"),
        getListeningLesson(token, selectedLesson.id),
      ]);
      setResult(response);
      if (response.xpEarned !== undefined || response.nonLaEarned !== undefined) {
        showRewardPopup(response.xpEarned ?? 0, response.nonLaEarned ?? 0);
      }
      setLessons(updatedLessons);
      setSelectedLesson(updatedLesson);
      setError(null);
    } catch {
      setError("Could not submit your listening answers.");
    } finally {
      setSubmitting(false);
    }
  }

  async function bookmarkLesson() {
    const token = getStoredToken();
    if (!token || !selectedLesson) {
      router.replace("/login");
      return;
    }
    try {
      await createBookmark(token, "LISTENING", selectedLesson.id);
      messageApi.success("Bookmark saved");
    } catch {
      messageApi.warning("Bookmark already exists or cannot be saved.");
    }
  }

  return (
    <>
      {contextHolder}
      <PracticePageFrame
        title="Listening practice"
        subtitle="Listen, answer every question, then review your score."
        loading={loading}
        emptyText="No published listening lessons yet"
        error={error}
        lessons={lessons}
        selectedId={selectedLesson?.id}
        premiumActive={premiumActive}
        onSelect={selectLesson}
      >
        {selectedLesson ? (
          <Card>
            <Space orientation="vertical" size={16} style={{ width: "100%" }}>
              <LessonHeader lesson={selectedLesson} />
              <Button onClick={bookmarkLesson}>Bookmark</Button>
              {selectedLesson.audioUrl && selectedLesson.audioUrl.trim() ? (
                <audio controls src={selectedLesson.audioUrl.trim()} style={{ width: "100%" }} />
              ) : null}
              <Alert type="info" showIcon title="Transcript" description={selectedLesson.transcript} />
              <QuestionSet
                questions={selectedLesson.questions}
                selectedAnswers={answers}
                submitting={submitting}
                result={result}
                onSelect={(questionId, answerOptionId) =>
                  setAnswers((current) => ({ ...current, [questionId]: answerOptionId }))
                }
                onSubmit={submit}
              />
            </Space>
          </Card>
        ) : null}
      </PracticePageFrame>
    </>
  );
}

function PracticePageFrame({
  title,
  subtitle,
  loading,
  emptyText,
  error,
  lessons,
  selectedId,
  premiumActive,
  onSelect,
  children,
}: {
  title: string;
  subtitle: string;
  loading: boolean;
  emptyText: string;
  error: string | null;
  lessons: LessonSummary[];
  selectedId?: number;
  premiumActive: boolean;
  onSelect: (lesson: LessonSummary) => void;
  children: React.ReactNode;
}) {
  return (
    <AppShell>
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2} style={{ marginBottom: 4 }}>
            {title}
          </Typography.Title>
          <Typography.Text type="secondary">{subtitle}</Typography.Text>
        </div>

        {error ? <ErrorState title={error} /> : null}
        {loading ? (
          <LoadingState label={`Loading ${title.toLowerCase()}`} />
        ) : lessons.length === 0 ? (
          <MascotCoach
            message={emptyText}
            title="Nothing to practice yet"
            tone="empty"
            variant="empty"
          />
        ) : (
          <div className="edify-learning-layout">
            <Card>
              <div className="edify-learning-list">
                {lessons.map((lesson) => (
                  <Button className="edify-learning-row" type={lesson.id === selectedId ? "primary" : "text"} key={lesson.id} onClick={() => onSelect(lesson)}>
                    <Space>
                      <span className="edify-learning-row-title">{lesson.title}</span>
                      <Space size={4}>
                        {lesson.accessLabel === "PREMIUM" && !premiumActive ? <Lock size={14} color="currentColor" /> : null}
                        <Tag
                          className={lesson.accessLabel === "PREMIUM" && !premiumActive ? "" : lesson.completed ? "" : "edify-level-tag"}
                          color={lesson.accessLabel === "PREMIUM" && !premiumActive ? "purple" : lesson.completed ? "green" : "default"}
                        >
                          {lesson.accessLabel === "PREMIUM" && !premiumActive ? "Premium" : lesson.completed ? "Done" : lesson.level}
                        </Tag>
                      </Space>
                    </Space>
                  </Button>
                ))}
              </div>
            </Card>
            {children}
          </div>
        )}
      </Space>
    </AppShell>
  );
}

function LessonHeader({ lesson }: { lesson: LessonSummary }) {
  return (
    <div>
      <Space wrap>
        <Tag color="blue">{lesson.level}</Tag>
        <Tag>{lesson.topic}</Tag>
        {lesson.accessLabel === "PREMIUM" ? <Tag color="purple">Premium</Tag> : null}
        <Tag color={lesson.completed ? "green" : "default"}>{lesson.completed ? "Completed" : "Practice"}</Tag>
      </Space>
      <Typography.Title level={3} style={{ margin: "8px 0 0" }}>
        {lesson.title}
      </Typography.Title>
    </div>
  );
}
