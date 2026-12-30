"use client";

import { Alert, Button, Card, ConfigProvider, Form, Input, Typography } from "antd";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";

import { BrandLogo } from "@/components/brand/BrandLogo";
import { registerStudent } from "@/lib/auth-api";
import { storeSession } from "@/lib/auth";
import { edifyTheme } from "@/lib/brand-theme";

type RegisterForm = {
  email: string;
  username: string;
  password: string;
};

export default function RegisterPage() {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(values: RegisterForm) {
    setError(null);

    try {
      const response = await registerStudent(values);
      storeSession(response.token, response.user.roles);
      router.push("/onboarding");
    } catch {
      setError("Registration failed. Check that email and username are available.");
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
          <Typography.Title level={2}>Create account</Typography.Title>
          <Typography.Paragraph type="secondary">
            Start tracking your English learning progress.
          </Typography.Paragraph>

          {error ? <Alert className="mb-4" type="error" showIcon title={error} /> : null}

          <Form layout="vertical" onFinish={handleSubmit}>
            <Form.Item
              label="Email"
              name="email"
              rules={[
                { required: true, message: "Enter your email" },
                { type: "email", message: "Enter a valid email" },
              ]}
            >
              <Input autoComplete="email" />
            </Form.Item>
            <Form.Item
              label="Username"
              name="username"
              rules={[
                { required: true, message: "Enter your username" },
                { min: 3, message: "Username must be at least 3 characters" },
              ]}
            >
              <Input autoComplete="username" />
            </Form.Item>
            <Form.Item
              label="Password"
              name="password"
              rules={[
                { required: true, message: "Enter your password" },
                { min: 8, message: "Password must be at least 8 characters" },
              ]}
            >
              <Input.Password autoComplete="new-password" />
            </Form.Item>
            <Button type="primary" htmlType="submit" block>
              Register
            </Button>
          </Form>

          <Typography.Paragraph className="mt-4 mb-0 text-center">
            Already have an account? <Link href="/login">Log in</Link>
          </Typography.Paragraph>
        </Card>
      </main>
    </ConfigProvider>
  );
}
