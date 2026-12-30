"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { Button, Card, Form, InputNumber, Select, Space, Typography, message } from "antd";

import { AppShell } from "@/components/layout/AppShell";
import { getStoredToken } from "@/lib/auth";
import {
  createVocabularySession,
  type VocabularyFlashcardSource,
} from "@/lib/vocabulary-api";

const levels = ["A1", "A2", "B1", "B2", "C1", "C2"];

const sourceOptions: { value: VocabularyFlashcardSource; label: string; description: string }[] = [
  {
    value: "NEW_WORDS",
    label: "New words",
    description: "Words you have not learned yet",
  },
  {
    value: "REVIEW_WORDS",
    label: "Review queue",
    description: "Words your review state has scheduled",
  },
  {
    value: "BOOKMARKED_WORDS",
    label: "Bookmarked words",
    description: "Words you saved for later",
  },
  {
    value: "LEARNED_WORDS",
    label: "Learned words",
    description: "Words you already marked as learned",
  },
  {
    value: "ALL_ACCESSIBLE_WORDS",
    label: "All accessible words",
    description: "Every published word you can study",
  },
];

type FormValues = {
  topic?: string;
  level?: string;
  wordCount: number;
  wordSource: VocabularyFlashcardSource;
};

export default function CreateVocabularySessionPage() {
  const router = useRouter();
  const [submitting, setSubmitting] = useState(false);
  const [messageApi, contextHolder] = message.useMessage();

  async function submit(values: FormValues) {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    setSubmitting(true);
    try {
      const session = await createVocabularySession(token, {
        topic: values.topic === "all" ? undefined : values.topic,
        level: values.level === "all" ? undefined : values.level,
        wordCount: values.wordCount,
        wordSource: values.wordSource,
        reviewMode:
          values.wordSource === "REVIEW_WORDS" || values.wordSource === "LEARNED_WORDS",
      });
      if (session.actualWordCount < session.requestedWordCount) {
        messageApi.info(
          `Only ${session.actualWordCount} matching words are available. Starting with those.`,
        );
      }
      router.push(`/vocabulary/learn/${session.id}`);
    } catch {
      messageApi.error("Could not start a flashcard session with those filters.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2} style={{ marginBottom: 4 }}>
            Start vocabulary flashcards
          </Typography.Title>
          <Typography.Text type="secondary">
            Choose a focus and let EDIFY build a short practice session.
          </Typography.Text>
        </div>

        <Card>
          <Form<FormValues>
            layout="vertical"
            initialValues={{
              level: "all",
              topic: "all",
              wordCount: 10,
              wordSource: "NEW_WORDS",
            }}
            onFinish={submit}
          >
            <Form.Item label="Word source" name="wordSource" rules={[{ required: true, message: "Choose a source" }]}>
              <Select
                options={sourceOptions.map((option) => ({
                  value: option.value,
                  label: option.label,
                  title: option.description,
                }))}
              />
            </Form.Item>
            <Form.Item label="Topic" name="topic">
              <Select
                options={[
                  { value: "all", label: "Any topic" },
                  { value: "Business", label: "Business" },
                  { value: "Travel", label: "Travel" },
                  { value: "Daily life", label: "Daily life" },
                  { value: "Academic", label: "Academic" },
                ]}
              />
            </Form.Item>
            <Form.Item label="Level" name="level">
              <Select
                options={[
                  { value: "all", label: "Any level" },
                  ...levels.map((level) => ({ value: level, label: level })),
                ]}
              />
            </Form.Item>
            <Form.Item
              label="Number of words"
              name="wordCount"
              rules={[{ required: true, message: "Choose how many words to study" }]}
            >
              <InputNumber min={1} max={50} style={{ width: "100%" }} />
            </Form.Item>
            <Button type="primary" htmlType="submit" loading={submitting}>
              Start session
            </Button>
          </Form>
        </Card>
      </Space>
    </AppShell>
  );
}
