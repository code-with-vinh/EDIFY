"use client";

import { useEffect, useState, type ComponentType } from "react";
import { useRouter } from "next/navigation";
import { Typography, message } from "antd";
import {
  Award,
  BookOpen,
  CalendarCheck,
  ClipboardCheck,
  Coins,
  Crown,
  Flame,
  GraduationCap,
  ListChecks,
  Lock,
  Sparkles,
  Star,
  TrendingUp,
  Trophy,
  Zap,
  type LucideProps,
} from "lucide-react";

import { ErrorState } from "@/components/feedback/ErrorState";
import { BanhMiIcon } from "@/components/brand/BanhMiIcon";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { getStoredToken } from "@/lib/auth";
import { getAchievements, type Achievement, type AchievementsSummary } from "@/lib/achievements-api";

const ICONS: Record<string, ComponentType<LucideProps>> = {
  Sparkles,
  Flame,
  Star,
  Zap,
  TrendingUp,
  Award,
  Crown,
  CalendarCheck,
  Trophy,
  ListChecks,
  ClipboardCheck,
  BookOpen,
  GraduationCap,
};

function AchievementCard({ achievement }: { achievement: Achievement }) {
  const Icon = ICONS[achievement.icon] ?? Trophy;
  const percent =
    achievement.threshold > 0
      ? Math.min(100, Math.round((achievement.currentValue / achievement.threshold) * 100))
      : 0;

  return (
    <div className={`edify-achievement-card ${achievement.unlocked ? "is-unlocked" : "is-locked"}`}>
      <div className="edify-achievement-icon">
        {achievement.unlocked ? <Icon size={26} /> : <Lock size={22} />}
      </div>
      <div className="edify-achievement-body">
        <div className="edify-achievement-head">
          <span className="edify-achievement-title">{achievement.title}</span>
          <span className="edify-achievement-reward">
            <BanhMiIcon size={20} /> {achievement.nonLaReward}
          </span>
        </div>
        <span className="edify-achievement-desc">{achievement.description}</span>
        {achievement.unlocked ? (
          <span className="edify-achievement-unlocked-tag">Unlocked</span>
        ) : (
          <div className="edify-achievement-progress">
            <div className="edify-achievement-progress-track" aria-hidden="true">
              <div className="edify-achievement-progress-fill" style={{ width: `${percent}%` }} />
            </div>
            <span className="edify-achievement-progress-text">
              {achievement.currentValue}/{achievement.threshold}
            </span>
          </div>
        )}
      </div>
    </div>
  );
}

export default function AchievementsPage() {
  const router = useRouter();
  const [summary, setSummary] = useState<AchievementsSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [messageApi, contextHolder] = message.useMessage();

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    getAchievements(token)
      .then((data) => {
        setSummary(data);
        setError(null);
        data.newlyUnlocked.forEach((achievement) => {
          messageApi.success(`Achievement unlocked: ${achievement.title} (+${achievement.nonLaReward} Bánh Mì)`);
        });
      })
      .catch(() => setError("Could not load your achievements."))
      .finally(() => setLoading(false));
  }, [router, messageApi]);

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading achievements" />
      </AppShell>
    );
  }

  if (error || !summary) {
    return (
      <AppShell>
        <ErrorState title={error ?? "Achievements are unavailable."} />
      </AppShell>
    );
  }

  return (
    <AppShell>
      {contextHolder}
      <div className="edify-achievements-page">
        <div className="edify-achievements-header">
          <Typography.Title level={2} style={{ marginBottom: 4 }}>
            Achievements
          </Typography.Title>
          <Typography.Text type="secondary">
            {summary.unlockedCount} of {summary.totalCount} unlocked. Earn Banh Mi by hitting milestones.
          </Typography.Text>
        </div>

        <div className="edify-achievements-grid">
          {summary.achievements.map((achievement) => (
            <AchievementCard key={achievement.code} achievement={achievement} />
          ))}
        </div>
      </div>
    </AppShell>
  );
}
