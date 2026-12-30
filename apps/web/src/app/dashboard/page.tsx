"use client";

import { useEffect, useMemo, useState } from "react";

import { getStoredToken } from "@/lib/auth";
import type { LeaderboardScope, RankingPeriod } from "@/lib/ranking-api";
import { useRouter } from "next/navigation";

import { AppShell } from "@/components/layout/AppShell";
import { LanguageProvider, useI18n } from "@/components/dashboard/pixel/LanguageProvider";
import { LanguageSwitcher } from "@/components/dashboard/pixel/LanguageSwitcher";
import { PixelDashboardShell } from "@/components/dashboard/pixel/PixelDashboardShell";
import { MascotPanel } from "@/components/dashboard/pixel/MascotPanel";
import { StreakPanel } from "@/components/dashboard/pixel/StreakPanel";
import { CharacterPanel } from "@/components/dashboard/pixel/CharacterPanel";
import { SkillCityPanel } from "@/components/dashboard/pixel/SkillCityPanel";
import { HintBar } from "@/components/dashboard/pixel/HintBar";
import { LeaderboardPanel } from "@/components/dashboard/pixel/LeaderboardPanel";
import { useDashboardData } from "@/components/dashboard/pixel/useDashboardData";
import { useLeaderboard } from "@/components/dashboard/pixel/useLeaderboard";

/**
 * Pixel dashboard route (Requirements 1, 10, 12).
 *
 * The page reuses the shared {@link AppShell} so the header — brand, primary
 * navigation (including the Study / My learning dropdowns), and account actions
 * — is identical to every other page in the app. The three-column pixel layout
 * is rendered as the AppShell content via {@link PixelDashboardShell}. The
 * dashboard's interface-language switch lives in a compact toolbar above the
 * columns (kept out of the shared header so the header stays uniform), and the
 * dashboard subtree is wrapped in {@link LanguageProvider} so every panel that
 * consumes `useI18n()` re-renders on a language change (Req 12.4, 12.5).
 */
export default function DashboardPage() {
  return (
    <LanguageProvider>
      <DashboardShell />
    </LanguageProvider>
  );
}

function DashboardShell() {
  const { locale, setLocale } = useI18n();

  return (
    <AppShell
      contentClassName="pixel-dashboard-content"
      headerExtra={<LanguageSwitcher locale={locale} onChange={setLocale} />}
    >
      <DashboardBody />
    </AppShell>
  );
}

/**
 * Orchestrator that wires the pixel dashboard layout to the data hooks.
 *
 * Reads the JWT and redirects to `/login` when absent (existing auth pattern),
 * drives {@link useDashboardData} (streak / level / XP / resources / avatar) and
 * {@link useLeaderboard} for the active scope, and passes each panel its typed
 * props plus a `PanelStatus` so skeleton/error states never shift sibling
 * panels (Req 10.1, 10.2, 10.3). Locale-resolved weekday labels are recomputed
 * on a language switch so the streak indicators re-render in the active
 * language (Req 4.3, 12.5).
 */
function DashboardBody() {
  const router = useRouter();
  const { t } = useI18n();

  const [scope, setScope] = useState<LeaderboardScope>("GLOBAL");
  const [period, setPeriod] = useState<RankingPeriod>("WEEKLY");

  // Redirect to /login when there is no session (existing behaviour).
  useEffect(() => {
    if (!getStoredToken()) {
      router.replace("/login");
    }
  }, [router]);

  // Locale-resolved weekday labels in render order (T2..CN / Mon..Sun). A new
  // array on each locale change re-derives the streak indicators so the panel
  // re-renders in the active language (Req 4.3, 12.5).
  const weekdayLabels = useMemo(
    () => [
      t("weekday.mon"),
      t("weekday.tue"),
      t("weekday.wed"),
      t("weekday.thu"),
      t("weekday.fri"),
      t("weekday.sat"),
      t("weekday.sun"),
    ],
    [t],
  );

  const { data, status, dashboard } = useDashboardData(weekdayLabels);
  const leaderboard = useLeaderboard(scope, period);

  useEffect(() => {
    if (status !== "ready" || !dashboard) {
      return;
    }

    if (!dashboard.currentLevel) {
      router.replace("/onboarding");
    } else if (!dashboard.placement) {
      router.replace("/onboarding/placement");
    }
  }, [dashboard, router, status]);

  const left = (
    <>
      <MascotPanel />
      <StreakPanel
        streakCount={data?.streakCount ?? 0}
        weekdays={data?.weekdays ?? []}
        status={status}
      />
      <CharacterPanel
        username={data?.username ?? ""}
        avatarUrl={data?.avatarUrl ?? null}
        avatarEquipment={data?.avatarEquipment ?? dashboard?.avatarEquipment ?? []}
        level={data?.level ?? 0}
        levelXp={data?.levelXp ?? 0}
        levelXpTarget={data?.levelXpTarget ?? 0}
        resources={data?.resources ?? { star: 0, coin: 0 }}
        status={status}
      />
    </>
  );

  const center = (
    <>
      <SkillCityPanel skillLevels={data?.skillLevels} />
      <HintBar />
    </>
  );

  const right = (
    <LeaderboardPanel
      scope={scope}
      onScopeChange={setScope}
      period={period}
      onPeriodChange={setPeriod}
      entries={leaderboard.entries}
      currentUser={leaderboard.currentUser}
      status={leaderboard.status}
    />
  );

  return <PixelDashboardShell left={left} center={center} right={right} />;
}
