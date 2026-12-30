"use client";

import { Alert, Button, Card, ConfigProvider, Form, Input, Typography } from "antd";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useState } from "react";

import { BrandLogo } from "@/components/brand/BrandLogo";
import { ApiError } from "@/lib/api";
import { confirmPasswordReset } from "@/lib/auth-api";
import { edifyTheme } from "@/lib/brand-theme";

type ResetForm = {
  newPassword: string;
  confirmPassword: string;
};

function ResetPasswordCard() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const token = searchParams.get("token") ?? "";
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(values: ResetForm) {
    setError(null);

    if (!token) {
      setError("This reset link is invalid or incomplete. Request a new one from the login page.");
      return;
    }

    setSubmitting(true);
    try {
      await confirmPasswordReset(token, values.newPassword);
      setDone(true);
      setTimeout(() => router.push("/login"), 1800);
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        setError("This reset link has expired or already been used. Request a new one.");
      } else {
        setError("Could not reset your password. Please try again.");
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Card className="edify-auth-card">
      <Link href="/" className="edify-auth-brand">
        <BrandLogo />
        <Typography.Text strong>EDIFY</Typography.Text>
      </Link>
      <Typography.Title level={2}>Set a new password</Typography.Title>
      <Typography.Paragraph type="secondary">
        Choose a new password for your account.
      </Typography.Paragraph>

      {error ? <Alert className="mb-4" type="error" showIcon title={error} /> : null}
      {done ? (
        <Alert
          className="mb-4"
          type="success"
          showIcon
          title="Password updated. Redirecting you to log in..."
        />
      ) : null}

      {!done ? (
        <Form layout="vertical" onFinish={handleSubmit}>
          <Form.Item
            label="New password"
            name="newPassword"
            rules={[
              { required: true, message: "Enter a new password" },
              { min: 8, message: "Password must be at least 8 characters" },
            ]}
          >
            <Input.Password autoComplete="new-password" />
          </Form.Item>
          <Form.Item
            label="Confirm new password"
            name="confirmPassword"
            dependencies={["newPassword"]}
            rules={[
              { required: true, message: "Re-enter your new password" },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  if (!value || getFieldValue("newPassword") === value) {
                    return Promise.resolve();
                  }
                  return Promise.reject(new Error("Passwords do not match"));
                },
              }),
            ]}
          >
            <Input.Password autoComplete="new-password" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={submitting}>
            Update password
          </Button>
        </Form>
      ) : null}

      <div className="mt-4 text-sm">
        <Link href="/login">Back to login</Link>
      </div>
    </Card>
  );
}

export default function ResetPasswordPage() {
  return (
    <ConfigProvider theme={edifyTheme}>
      <main className="edify-auth-page">
        <Suspense fallback={null}>
          <ResetPasswordCard />
        </Suspense>
      </main>
    </ConfigProvider>
  );
}
