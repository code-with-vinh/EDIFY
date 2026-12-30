"use client";

import { useEffect, useState } from "react";
import { CheckCircle2, Lock } from "lucide-react";
import { useRouter } from "next/navigation";
import { Alert, Button, Card, message, Space, Tag, Typography } from "antd";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { MascotCoach } from "@/components/mascot/MascotCoach";
import {
  completeGrammarLesson,
  getGrammarLesson,
  getGrammarLessons,
  type GrammarLesson,
  type GrammarLessonSummary,
} from "@/lib/grammar-api";
import { getStoredToken } from "@/lib/auth";
import { getCurrentSubscription } from "@/lib/subscription-api";
import { createBookmark } from "@/lib/personalization-api";
import { showRewardPopup } from "@/lib/reward-trigger";

export default function GrammarPage() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const [lessons, setLessons] = useState<GrammarLessonSummary[]>([]);
  const [selectedLesson, setSelectedLesson] = useState<GrammarLesson | null>(null);
  const [premiumActive, setPremiumActive] = useState(false);
  const [loading, setLoading] = useState(true);
  const [completing, setCompleting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    Promise.all([getGrammarLessons(token), getCurrentSubscription(token).catch(() => null)])
      .then(([items, subscription]) => {
        const active = Boolean(subscription?.active);
        setPremiumActive(active);
        setLessons(items);
        const firstAvailable = items.find((item) => item.accessLabel !== "PREMIUM" || active);
        if (firstAvailable) {
          return getGrammarLesson(token, firstAvailable.id);
        }
        return null;
      })
      .then((detail) => {
        setSelectedLesson(detail);
      })
      .catch(() => setError("Could not load grammar lessons. Please sign in again."))
      .finally(() => setLoading(false));
  }, [router]);

  async function selectLesson(lesson: GrammarLessonSummary) {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    if (lesson.accessLabel === "PREMIUM" && !premiumActive) {
      setSelectedLesson(null);
      setError("This Premium lesson is locked until your subscription is active.");
      return;
    }

    try {
      setSelectedLesson(await getGrammarLesson(token, lesson.id));
      setError(null);
    } catch {
      setError("Could not open this lesson.");
    }
  }

  async function completeLesson() {
    const token = getStoredToken();

    if (!token || !selectedLesson) {
      router.replace("/login");
      return;
    }

    setCompleting(true);
    try {
      const reward = await completeGrammarLesson(token, selectedLesson.id);
      if (reward && (reward.xpEarned > 0 || reward.nonLaEarned > 0)) {
        showRewardPopup(reward.xpEarned, reward.nonLaEarned);
      }
      const [updatedLessons, updatedLesson] = await Promise.all([
        getGrammarLessons(token),
        getGrammarLesson(token, selectedLesson.id),
      ]);
      setLessons(updatedLessons);
      setSelectedLesson(updatedLesson);
      setError(null);
    } catch {
      setError("Could not complete this lesson.");
    } finally {
      setCompleting(false);
    }
  }

  async function bookmarkLesson() {
    const token = getStoredToken();
    if (!token || !selectedLesson) {
      router.replace("/login");
      return;
    }
    try {
      await createBookmark(token, "GRAMMAR", selectedLesson.id);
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
            Grammar lessons
          </Typography.Title>
          <Typography.Text type="secondary">Read focused explanations and mark lessons complete.</Typography.Text>
        </div>

        {error ? <ErrorState title={error} /> : null}
        {loading ? (
          <LoadingState label="Loading grammar lessons" />
        ) : lessons.length === 0 ? (
          <MascotCoach
            message="No grammar lessons are published yet. Check another module while I wait for new practice."
            title="No grammar yet"
            tone="empty"
            variant="empty"
          />
        ) : (
          <div className="edify-learning-layout">
            <Card>
              <div className="edify-learning-list">
                {lessons.map((lesson) => (
                  <Button className="edify-learning-row" type={selectedLesson?.id === lesson.id ? "primary" : "text"} key={lesson.id} onClick={() => selectLesson(lesson)}>
                    <Space>
                      <span className="edify-learning-row-title">{lesson.title}</span>
                      {lesson.accessLabel === "PREMIUM" && !premiumActive ? (
                        <Lock size={16} color="currentColor" />
                      ) : lesson.completed ? (
                        <CheckCircle2 size={16} color="currentColor" />
                      ) : null}
                    </Space>
                  </Button>
                ))}
              </div>
            </Card>

            {selectedLesson ? (
              <Card>
                <Space orientation="vertical" size={16} style={{ width: "100%" }}>
                  <Space wrap>
                    <Tag color="blue">{selectedLesson.level}</Tag>
                    <Tag>{selectedLesson.topic}</Tag>
                    {selectedLesson.accessLabel === "PREMIUM" ? <Tag color="purple">Premium</Tag> : null}
                    <Tag color={selectedLesson.completed ? "green" : "default"}>
                      {selectedLesson.completed ? "Completed" : "In progress"}
                    </Tag>
                  </Space>

                  <Typography.Title level={3} style={{ margin: 0 }}>
                    {selectedLesson.title}
                  </Typography.Title>

                  {selectedLesson.explanationBlocks.map((block) => (
                    <Typography.Paragraph key={block}>{block}</Typography.Paragraph>
                  ))}

                  {selectedLesson.examples.length ? (
                    <Alert
                      type="info"
                      showIcon
                      title="Examples"
                      description={
                        <Space orientation="vertical">
                          {selectedLesson.examples.map((example) => (
                            <Typography.Text key={example}>{example}</Typography.Text>
                          ))}
                        </Space>
                      }
                    />
                  ) : null}

                  <Button
                    type="primary"
                    icon={<CheckCircle2 size={16} />}
                    loading={completing}
                    disabled={selectedLesson.completed}
                    onClick={completeLesson}
                  >
                    {selectedLesson.completed ? "Completed" : "Complete lesson"}
                  </Button>
                  <Button onClick={bookmarkLesson}>Bookmark</Button>
                </Space>
              </Card>
            ) : null}
          </div>
        )}
      </Space>
    </AppShell>
  );
}
