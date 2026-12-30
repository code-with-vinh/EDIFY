"use client";

import { Alert, Button, Card, ConfigProvider, Typography } from "antd";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense, useEffect, useRef, useState } from "react";

import { BrandLogo } from "@/components/brand/BrandLogo";
import { verifyEmail } from "@/lib/auth-api";
import { edifyTheme } from "@/lib/brand-theme";

type Status = "verifying" | "success" | "invalid" | "missing";

function VerifyEmailCard() {
  const searchParams = useSearchParams();
  const token = searchParams.get("token") ?? "";
  const [status, setStatus] = useState<Status>(token ? "verifying" : "missing");
  const started = useRef(false);

  useEffect(() => {
    if (!token || started.current) {
      return;
    }
    started.current = true;
    verifyEmail(token)
      .then(() => setStatus("success"))
      .catch(() => setStatus("invalid"));
  }, [token]);

  return (
    <Card className="edify-auth-card">
      <Link href="/" className="edify-auth-brand">
        <BrandLogo />
        <Typography.Text strong>EDIFY</Typography.Text>
      </Link>
      <Typography.Title level={2}>Email verification</Typography.Title>

      {status === "verifying" ? (
        <Alert className="mb-4" type="info" showIcon title="Verifying your email..." />
      ) : null}
      {status === "success" ? (
        <Alert
          className="mb-4"
          type="success"
          showIcon
          title="Your email is verified. Thank you!"
        />
      ) : null}
      {status === "invalid" ? (
        <Alert
          className="mb-4"
          type="error"
          showIcon
          title="This verification link is invalid or has expired."
        />
      ) : null}
      {status === "missing" ? (
        <Alert
          className="mb-4"
          type="warning"
          showIcon
          title="No verification token found in the link."
        />
      ) : null}

      <div className="mt-4">
        <Link href="/dashboard">
          <Button type="primary" block>
            Go to dashboard
          </Button>
        </Link>
      </div>
    </Card>
  );
}

export default function VerifyEmailPage() {
  return (
    <ConfigProvider theme={edifyTheme}>
      <main className="edify-auth-page">
        <Suspense fallback={null}>
          <VerifyEmailCard />
        </Suspense>
      </main>
    </ConfigProvider>
  );
}
