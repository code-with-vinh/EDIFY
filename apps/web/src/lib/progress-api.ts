import { apiRequest } from "./api";
import type { AvatarEquipment } from "./avatar-api";
import type { CurrencyWallet } from "./currency-api";
import type { RecommendationResponse } from "./personalization-api";
import type { RankingSummary } from "./ranking-api";
import type { LearnerLevel } from "./personalization-api";
import type { PlacementSkill } from "./placement-api";

export type ModuleType = "VOCABULARY" | "GRAMMAR" | "LISTENING" | "READING" | "QUIZ";

export type AttemptSummary = {
  attemptId: string;
  totalQuestions: number;
  correctAnswers: number;
  scorePercent: number;
};

export type LearningModule =
  | "VOCABULARY"
  | "GRAMMAR"
  | "LISTENING"
  | "READING"
  | "QUIZ"
  | "PROGRESS"
  | "DASHBOARD"
  | "PREFERENCES";

export type LearningActivity = {
  id: number;
  activityType: string;
  module: LearningModule | null;
  targetId: number | null;
  targetTitle: string | null;
  summary: string | null;
  score: number | null;
  metadataJson: string | null;
  createdAt: string;
};

export type VocabularyProgressSummary = {
  studiedWords: number;
  learnedWords: number;
  masteredWords: number;
  needsReviewWords: number;
  hardWords: number;
  bookmarkedWords: number;
  reviewQueueCount: number;
  knownWords: number;
  unknownWords: number;
  easyWords: number;
  masteryPercentage: number;
};

export type ModuleProgress = {
  module: ModuleType;
  completedCount: number;
  accessiblePublishedCount: number;
  completionPercentage: number;
};

export type RecentScore = AttemptSummary & {
  module: ModuleType;
  targetId: number | null;
  targetTitle: string | null;
  occurredAt: string | null;
};

export type ProgressSummary = {
  learnedVocabularyCount: number;
  completedLessonsByModule: Partial<Record<ModuleType, number>>;
  recentScores: AttemptSummary[];
  lastActivityAt: string | null;
  moduleCompletion: Partial<Record<ModuleType, number>>;
  vocabulary: VocabularyProgressSummary;
  modules: ModuleProgress[];
  recentScoreDetails: RecentScore[];
  recentVocabularyQuizAttempts: RecentScore[];
  lastActivities: LearningActivity[];
  lastActivityByModule: Partial<Record<LearningModule, LearningActivity>>;
  generatedAt: string;
};

export type NextActivity = {
  moduleType: ModuleType;
  title: string;
  href: string;
};

export type DashboardResponse = {
  welcomeMessage: string;
  currentLevel: string | null;
  learningGoal: string | null;
  todayTarget: Record<string, unknown>;
  modules: ModuleType[];
  progress: ProgressSummary;
  nextActivity: NextActivity;
  personalization?: RecommendationResponse | null;
  lastActivities: LearningActivity[];
  vocabularyReview: VocabularyProgressSummary;
  ranking: RankingSummary | null;
  wallet: CurrencyWallet | null;
  avatarEquipment: AvatarEquipment[];
  placement: {
    overallLevel: LearnerLevel;
    skillLevels: Partial<Record<PlacementSkill, LearnerLevel>>;
    confidence: number;
    weakSkills: PlacementSkill[];
    recommendedPath: string;
    nextGameArea: string;
    completedAt: string;
    retakeEligible: boolean;
    nextRetakeAt: string;
  } | null;
};

export function getDashboard(token: string) {
  return apiRequest<DashboardResponse>("/api/v1/me/dashboard", { token });
}

export function getMyProgress(token: string) {
  return apiRequest<ProgressSummary>("/api/v1/me/progress", { token });
}
