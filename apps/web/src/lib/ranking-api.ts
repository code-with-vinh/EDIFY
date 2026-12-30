import { apiRequest } from "./api";
import type { AvatarEquipment } from "./avatar-api";

export type RankingPeriod = "DAILY" | "WEEKLY";
export type LeaderboardScope = "GLOBAL" | "FRIENDS";

export type LeaderboardEntry = {
  userId: string;
  displayName: string;
  avatarUrl: string | null;
  level: string | null;
  rankPosition: number | null;
  points: number;
  earnedNonLa?: number;
  completedActivities: number;
  activeDays: number;
  streak: number | null;
  avatarEquipment?: AvatarEquipment[];
  currentStudent: boolean;
};

export type LeaderboardResponse = {
  scope: LeaderboardScope;
  period: RankingPeriod;
  periodKey: string;
  entries: LeaderboardEntry[];
  currentStudent: LeaderboardEntry | null;
};

export type RankingActivity = {
  id: number;
  sourceType: string;
  activityType: string;
  points: number;
  earnedNonLa?: number;
  score: number | null;
  occurredAt: string;
};

export type RankingSummary = {
  todayPoints: number;
  todayEarnedNonLa?: number;
  todayGlobalRank: number | null;
  todayFriendRank: number | null;
  weeklyPoints: number;
  weeklyEarnedNonLa?: number;
  weeklyGlobalRank: number | null;
  weeklyFriendRank: number | null;
  totalPoints: number;
  totalEarnedNonLa?: number;
  dailyBestRank: number | null;
  weeklyBestRank: number | null;
  currentStreak: number;
  friendCount: number;
  friendRequestCount: number;
  level: number;
  levelXp: number;
  levelXpTarget: number;
  recentRankingActivity: RankingActivity[];
};

export function getLeaderboard(
  token: string,
  scope: LeaderboardScope,
  period: RankingPeriod,
  periodKey?: string,
  limit = 20,
) {
  const params = new URLSearchParams({ period });
  if (periodKey) {
    params.set("periodKey", periodKey);
  }
  params.set("limit", String(limit));
  return apiRequest<LeaderboardResponse>(`/api/v1/leaderboard/${scope.toLowerCase()}?${params.toString()}`, { token });
}

export function getRankingSummary(token: string) {
  return apiRequest<RankingSummary>("/api/v1/me/ranking-summary", { token });
}
