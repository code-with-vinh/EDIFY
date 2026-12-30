"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Button, Card, message, Space, Tag, Typography } from "antd";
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
  getPracticeLessons,
  getReadingLesson,
  submitPracticeAttempt,
  type AttemptResponse,
  type LessonSummary,
  type ReadingLesson,
} from "@/lib/practice-api";
import { showRewardPopup } from "@/lib/reward-trigger";

export default function ReadingPage() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const [lessons, setLessons] = useState<LessonSummary[]>([]);
  const [selectedLesson, setSelectedLesson] = useState<ReadingLesson | null>(null);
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

    Promise.all([getPracticeLessons(token, "reading"), getCurrentSubscription(token).catch(() => null)])
      .then(([items, subscription]) => {
        const active = Boolean(subscription?.active);
        setPremiumActive(active);
        setLessons(items);
        const firstAvailable = items.find((item) => item.accessLabel !== "PREMIUM" || active);
        if (firstAvailable) {
          return getReadingLesson(token, firstAvailable.id);
        }
        return null;
      })
      .then((detail) => setSelectedLesson(detail))
      .catch(() => setError("Could not load reading practice. Please sign in again."))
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
      setError("This Premium reading lesson is locked until your subscription is active.");
      return;
    }

    try {
      setSelectedLesson(await getReadingLesson(token, lesson.id));
      setAnswers({});
      setResult(null);
      setError(null);
    } catch {
      setError("Could not open this reading lesson.");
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
        "reading",
        selectedLesson.id,
        Object.entries(answers).map(([questionId, answerOptionId]) => ({
          questionId: Number(questionId),
          answerOptionId,
        })),
      );
      const [updatedLessons, updatedLesson] = await Promise.all([
        getPracticeLessons(token, "reading"),
        getReadingLesson(token, selectedLesson.id),
      ]);
      setResult(response);
      if (response.xpEarned !== undefined || response.nonLaEarned !== undefined) {
        showRewardPopup(response.xpEarned ?? 0, response.nonLaEarned ?? 0);
      }
      setLessons(updatedLessons);
      setSelectedLesson(updatedLesson);
      setError(null);
    } catch {
      setError("Could not submit your reading answers.");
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
      await createBookmark(token, "READING", selectedLesson.id);
      messageApi.success("Bookmark saved");
    } catch {
      messageApi.warning("Bookmark already exists or cannot be saved.");
    }
  }

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2} style={{ marginBottom: 4 }}>
            Reading practice
          </Typography.Title>
          <Typography.Text type="secondary">Read the passage, answer every question, then review feedback.</Typography.Text>
        </div>

        {error ? <ErrorState title={error} /> : null}
        {loading ? (
          <LoadingState label="Loading reading practice" />
        ) : lessons.length === 0 ? (
          <MascotCoach
            message="No reading lessons are published yet. Try vocabulary or listening while I wait for new passages."
            title="No reading yet"
            tone="empty"
            variant="empty"
          />
        ) : (
          <div className="edify-learning-layout">
            <Card>
              <div className="edify-learning-list">
                {lessons.map((lesson) => (
                  <Button className="edify-learning-row" type={lesson.id === selectedLesson?.id ? "primary" : "text"} key={lesson.id} onClick={() => selectLesson(lesson)}>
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

            {selectedLesson ? (
              <Card>
                <Space orientation="vertical" size={16} style={{ width: "100%" }}>
                  <div>
                    <Space wrap>
                      <Tag color="blue">{selectedLesson.level}</Tag>
                      <Tag>{selectedLesson.topic}</Tag>
                      {selectedLesson.accessLabel === "PREMIUM" ? <Tag color="purple">Premium</Tag> : null}
                      <Tag color={selectedLesson.completed ? "green" : "default"}>
                        {selectedLesson.completed ? "Completed" : "Practice"}
                      </Tag>
                    </Space>
                    <Typography.Title level={3} style={{ margin: "8px 0 0" }}>
                      {selectedLesson.title}
                    </Typography.Title>
                  </div>

                  <Card type="inner">
                    <Typography.Paragraph style={{ whiteSpace: "pre-wrap", marginBottom: 0 }}>
                      {selectedLesson.passageContent}
                    </Typography.Paragraph>
                  </Card>
                  <Button onClick={bookmarkLesson}>Bookmark</Button>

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
          </div>
        )}
      </Space>
    </AppShell>
  );
}
