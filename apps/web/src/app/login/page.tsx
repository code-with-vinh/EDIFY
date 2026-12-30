"use client";

import { Alert, Button, Card, ConfigProvider, Form, Input, Typography } from "antd";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";

import { BrandLogo } from "@/components/brand/BrandLogo";
import { login, requestPasswordReset } from "@/lib/auth-api";
import { storeSession, type RoleCode } from "@/lib/auth";
import { edifyTheme } from "@/lib/brand-theme";
import { startPlacement } from "@/lib/placement-api";
import { getPreferences } from "@/lib/personalization-api";

type LoginForm = {
  emailOrUsername: string;
  password: string;
};

async function getLandingRoute(token: string, roles: RoleCode[]) {
  if (roles.includes("ADMIN") || roles.includes("STAFF")) {
    return "/admin/content";
  }

  let preferences;
  try {
    preferences = await getPreferences(token);
  } catch {
    return "/onboarding";
  }

  try {
    const placement = await startPlacement(token, preferences.level);
    return placement.status === "COMPLETED"
      ? "/dashboard"
      : "/onboarding/placement";
  } catch {
    return "/onboarding/placement";
  }
}

export default function LoginPage() {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [form] = Form.useForm<LoginForm>();

  async function handleSubmit(values: LoginForm) {
    setError(null);
    setNotice(null);

    try {
      const response = await login(values);
      storeSession(response.token, response.user.roles);
      router.push(await getLandingRoute(response.token, response.user.roles));
    } catch {
      setError("Login failed. Check your credentials and try again.");
    }
  }

  async function handlePasswordReset() {
    const emailOrUsername = form.getFieldValue("emailOrUsername");

    if (!emailOrUsername || !emailOrUsername.includes("@")) {
      setError("Enter your email address first to request password recovery.");
      return;
    }

    setError(null);
    setNotice(null);

    try {
      await requestPasswordReset(emailOrUsername);
      setNotice("If this email exists, a reset flow has been sent.");
    } catch {
      setError("Could not start password recovery. Please try again in a moment.");
    }
  }

  return (
    <ConfigProvider theme={edifyTheme}>
      <main className="edify-auth-page">
        <Card className="edify-auth-card">
          <Link href="/" className="edify-auth-brand">
            <BrandLogo />
            <Typography.Text strong>EDIFY</Typography.Text>
          </Link>
          <Typography.Title level={2}>Log in</Typography.Title>
          <Typography.Paragraph type="secondary">
            Continue your English learning activity.
          </Typography.Paragraph>

          {error ? <Alert className="mb-4" type="error" showIcon title={error} /> : null}
          {notice ? <Alert className="mb-4" type="success" showIcon title={notice} /> : null}

          <Form form={form} layout="vertical" onFinish={handleSubmit}>
            <Form.Item
              label="Email or username"
              name="emailOrUsername"
              rules={[{ required: true, message: "Enter your email or username" }]}
            >
              <Input autoComplete="username" />
            </Form.Item>
            <Form.Item
              label="Password"
              name="password"
              rules={[{ required: true, message: "Enter your password" }]}
            >
              <Input.Password autoComplete="current-password" />
            </Form.Item>
            <Button type="primary" htmlType="submit" block>
              Log in
            </Button>
          </Form>

          <div className="mt-4 flex items-center justify-between gap-3 text-sm">
            <Button type="link" className="p-0" onClick={handlePasswordReset}>
              Forgot password?
            </Button>
            <Link href="/register">Create account</Link>
          </div>
        </Card>
      </main>
    </ConfigProvider>
  );
}
