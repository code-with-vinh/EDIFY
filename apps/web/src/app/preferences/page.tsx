"use client";

import { useEffect, useState } from "react";
import { Alert, Button, Card, Form, Input, InputNumber, Select, Space, Typography } from "antd";
import { useRouter } from "next/navigation";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { getStoredToken } from "@/lib/auth";
import { getCurrentUser, updateCurrentUser, type UserProfile } from "@/lib/auth-api";
import {
  getPreferences,
  savePreferences,
  type LearnerPreferenceInput,
} from "@/lib/personalization-api";

export default function PreferencesPage() {
  const router = useRouter();
  const [form] = Form.useForm<LearnerPreferenceInput>();
  const [accountForm] = Form.useForm<{ username: string }>();
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [savingAccount, setSavingAccount] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [user, setUser] = useState<UserProfile | null>(null);

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    Promise.all([
      getCurrentUser(token).catch(() => null),
      getPreferences(token).catch(() => ({
        level: "A1",
        goal: "COMMUNICATION",
        focusAreas: ["COMMUNICATION"],
        dailyTargetType: "MINUTES",
        dailyTargetValue: 15,
        timezone: "Asia/Saigon",
      } satisfies LearnerPreferenceInput)),
    ])
      .then(([userResponse, preferencesResponse]) => {
        setUser(userResponse);
        accountForm.setFieldsValue({ username: userResponse?.username ?? "" });
        form.setFieldsValue({
          ...preferencesResponse,
          focusAreas: preferencesResponse.focusAreas?.length
            ? preferencesResponse.focusAreas
            : preferencesResponse.goal
              ? [preferencesResponse.goal]
              : ["COMMUNICATION"],
        });
      })
      .finally(() => setLoading(false));
  }, [accountForm, form, router]);

  async function submitAccount(values: { username: string }) {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    setSavingAccount(true);
    try {
      const updatedUser = await updateCurrentUser(token, { username: values.username.trim() });
      setUser(updatedUser);
      accountForm.setFieldsValue({ username: updatedUser.username });
      setNotice("Profile saved.");
      setError(null);
    } catch {
      setError("Could not save account information.");
    } finally {
      setSavingAccount(false);
    }
  }

  async function submit(values: LearnerPreferenceInput) {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    setSaving(true);
    try {
      await savePreferences(token, {
        ...values,
        goal: values.focusAreas?.[0] ?? values.goal,
        focusAreas: values.focusAreas?.length ? values.focusAreas : values.goal ? [values.goal] : [],
        timezone: null,
      });
      setNotice("Profile preferences saved.");
      setError(null);
    } catch {
      setError("Could not save profile preferences.");
    } finally {
      setSaving(false);
    }
  }

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading edit profile" />
      </AppShell>
    );
  }

  return (
    <AppShell>
      <Space
        orientation="vertical"
        size={20}
        style={{ width: "100%", maxWidth: 760, margin: "0 auto", display: "flex" }}
      >
        <div>
          <Typography.Title level={2}>Edit profile</Typography.Title>
          <Typography.Text type="secondary">
            Manage your account identity and learning preferences in one place.
          </Typography.Text>
        </div>
        {notice ? <Alert type="success" showIcon title={notice} /> : null}
        {error ? <ErrorState title={error} /> : null}
        <Card title="Account">
          <Form form={accountForm} layout="vertical" onFinish={submitAccount}>
            <Form.Item
              name="username"
              label="Username"
              rules={[
                { required: true, message: "Username is required." },
                { min: 3, max: 50, message: "Username must be 3-50 characters." },
                {
                  pattern: /^[A-Za-z0-9_]+$/,
                  message: "Use letters, numbers, and underscores only.",
                },
              ]}
            >
              <Input placeholder="Your username" />
            </Form.Item>
            <div>
              <Typography.Text type="secondary">Email</Typography.Text>
              <Typography.Paragraph style={{ margin: 0 }}>
                {user?.email ?? "No email available"}
              </Typography.Paragraph>
            </div>
            <Button type="primary" htmlType="submit" loading={savingAccount} style={{ marginTop: 16 }}>
              Save account
            </Button>
          </Form>
        </Card>
        <Card title="Learning preferences">
          <Form form={form} layout="vertical" onFinish={submit}>
            <Form.Item name="level" label="English level" rules={[{ required: true }]}>
              <Select
                options={["A1", "A2", "B1", "B2", "C1", "C2"].map((value) => ({ value, label: value }))}
              />
            </Form.Item>
            <Form.Item name="focusAreas" label="Focus areas" rules={[{ required: true }]}>
              <Select
                mode="multiple"
                options={[
                  ["COMMUNICATION", "Communication"],
                  ["EXAM_PREPARATION", "Exam preparation"],
                  ["VOCABULARY_IMPROVEMENT", "Vocabulary improvement"],
                  ["GRAMMAR_IMPROVEMENT", "Grammar improvement"],
                  ["LISTENING_IMPROVEMENT", "Listening improvement"],
                  ["READING_IMPROVEMENT", "Reading improvement"],
                  ["SPEAKING_SHADOWING", "Speaking / Shadowing"],
                ].map(([value, label]) => ({ value, label }))}
              />
            </Form.Item>
            <Form.Item name="dailyTargetType" label="Daily target type" rules={[{ required: true }]}>
              <Select
                options={[
                  { value: "MINUTES", label: "Minutes" },
                  { value: "WORDS", label: "Words" },
                  { value: "QUIZZES", label: "Quizzes" },
                ]}
              />
            </Form.Item>
            <Form.Item name="dailyTargetValue" label="Daily target" rules={[{ required: true }]}>
              <InputNumber min={1} style={{ width: "100%" }} />
            </Form.Item>
            <Button type="primary" htmlType="submit" loading={saving}>
              Save profile
            </Button>
          </Form>
        </Card>
      </Space>
    </AppShell>
  );
}
