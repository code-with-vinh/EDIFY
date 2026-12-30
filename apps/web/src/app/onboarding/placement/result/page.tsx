"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Card, ConfigProvider, message } from "antd";

import { PlacementResult } from "@/components/placement/PlacementResult";
import { getStoredToken } from "@/lib/auth";
import { edifyTheme } from "@/lib/brand-theme";
import { getCurrentPlacement, retakePlacement, type PlacementResult as PlacementResultData } from "@/lib/placement-api";

export default function PlacementResultPage() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const [result, setResult] = useState<PlacementResultData | null>(null);
  const [retaking, setRetaking] = useState(false);

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    getCurrentPlacement(token)
      .then((session) => {
        if (session.status !== "COMPLETED" || !session.result) {
          router.replace("/onboarding/placement");
          return;
        }
        setResult(session.result);
      })
      .catch(() => messageApi.error("Could not load your placement result."));
  }, [messageApi, router]);

  async function retake() {
    const token = getStoredToken();
    if (!token) return;
    setRetaking(true);
    try {
      await retakePlacement(token);
      router.push("/onboarding/placement");
    } catch {
      messageApi.warning("Your placement retake is not available yet.");
    } finally {
      setRetaking(false);
    }
  }

  return (
    <ConfigProvider theme={edifyTheme}>
      <main className="placement-page">
        {contextHolder}
        <div className="placement-shell">
          {result ? (
            <PlacementResult
              result={result}
              retaking={retaking}
              onDashboard={() => router.push("/dashboard")}
              onRetake={() => void retake()}
            />
          ) : <Card loading style={{ minHeight: 360 }} />}
        </div>
      </main>
    </ConfigProvider>
  );
}
