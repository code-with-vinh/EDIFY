"use client";

import { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Button, Card, Input, message, Select, Space, Tag, Typography } from "antd";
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
  getQuiz,
  getQuizzes,
  submitQuizAttempt,
  type Quiz,
  type QuizSkill,
  type QuizSummary,
} from "@/lib/quiz-api";
import type { AttemptResponse } from "@/lib/practice-api";
import { showRewardPopup } from "@/lib/reward-trigger";

const skillOptions: { value: QuizSkill | "ALL"; label: string }[] = [
  { value: "ALL", label: "All skills" },
  { value: "VOCABULARY", label: "Vocabulary" },
  { value: "GRAMMAR", label: "Grammar" },
  { value: "LISTENING", label: "Listening" },
  { value: "READING", label: "Reading" },
  { value: "GENERAL", label: "General" },
];

export default function QuizPage() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const [quizzes, setQuizzes] = useState<QuizSummary[]>([]);
  const [selectedQuiz, setSelectedQuiz] = useState<Quiz | null>(null);
  const [premiumActive, setPremiumActive] = useState(false);
  const [selectedSkill, setSelectedSkill] = useState<QuizSkill | "ALL">("ALL");
  const [topic, setTopic] = useState("");
  const [answers, setAnswers] = useState<SelectedAnswers>({});
  const [result, setResult] = useState<AttemptResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadQuizzes = useCallback(async () => {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    try {
      setLoading(true);
      const [quizItems, subscription] = await Promise.all([
        getQuizzes(token, {
          skill: selectedSkill === "ALL" ? undefined : selectedSkill,
          topic: topic.trim() || undefined,
        }),
        getCurrentSubscription(token).catch(() => null),
      ]);
      const active = Boolean(subscription?.active);
      setPremiumActive(active);
      setQuizzes(quizItems);
      const firstAvailable = quizItems.find((item) => item.accessLabel !== "PREMIUM" || active);
      if (firstAvailable) {
        setSelectedQuiz(await getQuiz(token, firstAvailable.id));
      } else {
        setSelectedQuiz(null);
      }
      setAnswers({});
      setResult(null);
      setError(null);
    } catch {
      setError("Could not load quizzes. Please sign in again.");
    } finally {
      setLoading(false);
    }
  }, [router, selectedSkill, topic]);

  useEffect(() => {
    const timeoutId = window.setTimeout(() => {
      loadQuizzes();
    }, 0);

    return () => window.clearTimeout(timeoutId);
  }, [loadQuizzes]);

  async function selectQuiz(quiz: QuizSummary) {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    if (quiz.accessLabel === "PREMIUM" && !premiumActive) {
      setSelectedQuiz(null);
      setError("This Premium quiz is locked until your subscription is active.");
      return;
    }

    try {
      setSelectedQuiz(await getQuiz(token, quiz.id));
      setAnswers({});
      setResult(null);
      setError(null);
    } catch {
      setError("Could not open this quiz.");
    }
  }

  async function submit() {
    const token = getStoredToken();

    if (!token || !selectedQuiz) {
      router.replace("/login");
      return;
    }

    setSubmitting(true);
    try {
      const response = await submitQuizAttempt(
        token,
        selectedQuiz.id,
        Object.entries(answers).map(([questionId, answerOptionId]) => ({
          questionId: Number(questionId),
          answerOptionId,
        })),
      );
      setResult(response);
      if (response.xpEarned !== undefined || response.nonLaEarned !== undefined) {
        showRewardPopup(response.xpEarned ?? 0, response.nonLaEarned ?? 0);
      }
      setError(null);
    } catch {
      setError("Could not submit your quiz answers.");
    } finally {
      setSubmitting(false);
    }
  }

  async function bookmarkQuiz() {
    const token = getStoredToken();
    if (!token || !selectedQuiz) {
      router.replace("/login");
      return;
    }
    try {
      await createBookmark(token, "QUIZ", selectedQuiz.id);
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
            Quizzes
          </Typography.Title>
          <Typography.Text type="secondary">Choose a topic or skill quiz, answer every question, and review feedback.</Typography.Text>
        </div>

        <Card>
          <Space wrap size={12}>
            <Select
              value={selectedSkill}
              options={skillOptions}
              style={{ width: 180 }}
              onChange={(value) => setSelectedSkill(value)}
            />
            <Input.Search
              value={topic}
              placeholder="Filter by topic"
              allowClear
              style={{ width: 240 }}
              onChange={(event) => setTopic(event.target.value)}
              onSearch={loadQuizzes}
            />
          </Space>
        </Card>

        {error ? <ErrorState title={error} /> : null}
        {loading ? (
          <LoadingState label="Loading quizzes" />
        ) : quizzes.length === 0 ? (
          <MascotCoach
            message="No quizzes match this filter. Clear the search or pick another skill and I will help you find a set."
            title="No quizzes found"
            tone="empty"
            variant="empty"
          />
        ) : (
          <div className="edify-learning-layout">
            <Card>
              <div className="edify-learning-list">
                {quizzes.map((quiz) => (
                  <Button className="edify-learning-row" type={quiz.id === selectedQuiz?.id ? "primary" : "text"} key={quiz.id} onClick={() => selectQuiz(quiz)}>
                    <Space>
                      <span className="edify-learning-row-title">{quiz.title}</span>
                      <Space size={3}>
                        {quiz.accessLabel === "PREMIUM" && !premiumActive ? <Lock size={14} color="currentColor" /> : null}
                        <Tag
                          className={quiz.accessLabel === "PREMIUM" && !premiumActive ? "" : "edify-level-tag"}
                          color={quiz.accessLabel === "PREMIUM" ? "purple" : "default"}
                        >
                          {quiz.accessLabel === "PREMIUM" && !premiumActive ? "Premium" : quiz.skill}
                        </Tag>
                      </Space>
                    </Space>
                  </Button>
                ))}
              </div>
            </Card>

            {selectedQuiz ? (
              <Card>
                <Space orientation="vertical" size={16} style={{ width: "100%" }}>
                  <div>
                    <Space wrap>
                      {selectedQuiz.level ? <Tag color="blue">{selectedQuiz.level}</Tag> : null}
                      {selectedQuiz.topic ? <Tag>{selectedQuiz.topic}</Tag> : null}
                      {selectedQuiz.accessLabel === "PREMIUM" ? <Tag color="purple">Premium</Tag> : null}
                      <Tag color="purple">{selectedQuiz.skill}</Tag>
                    </Space>
                    <Typography.Title level={3} style={{ margin: "8px 0 0" }}>
                      {selectedQuiz.title}
                    </Typography.Title>
                    {selectedQuiz.description ? (
                      <Typography.Text type="secondary">{selectedQuiz.description}</Typography.Text>
                    ) : null}
                  </div>
                  <Button onClick={bookmarkQuiz}>Bookmark</Button>

                  <QuestionSet
                    questions={selectedQuiz.questions}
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
