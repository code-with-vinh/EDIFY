import { apiRequest } from "./api";

export type Achievement = {
  code: string;
  title: string;
  description: string;
  icon: string;
  metric: string;
  threshold: number;
  nonLaReward: number;
  currentValue: number;
  unlocked: boolean;
  unlockedAt: string | null;
};

export type AchievementsSummary = {
  unlockedCount: number;
  totalCount: number;
  achievements: Achievement[];
  newlyUnlocked: Achievement[];
};

export function getAchievements(token: string) {
  return apiRequest<AchievementsSummary>("/api/v1/me/achievements", { token });
}
