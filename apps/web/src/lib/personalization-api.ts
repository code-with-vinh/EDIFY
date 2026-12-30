import { apiRequest, PHASE2_ENDPOINTS } from "./api";
import type { LearningActivity } from "./progress-api";

export type LearnerLevel = "A1" | "A2" | "B1" | "B2" | "C1" | "C2";
export type LearningGoal =
  | "COMMUNICATION"
  | "EXAM_PREPARATION"
  | "VOCABULARY_IMPROVEMENT"
  | "GRAMMAR_IMPROVEMENT"
  | "LISTENING_IMPROVEMENT"
  | "READING_IMPROVEMENT"
  | "SPEAKING_SHADOWING";
export type DailyTargetType = "MINUTES" | "WORDS" | "QUIZZES";
export type ContentType = "VOCABULARY" | "GRAMMAR" | "LISTENING" | "READING" | "QUIZ";

export type LearnerPreference = {
  id: number;
  level: LearnerLevel;
  goal: LearningGoal;
  focusAreas: LearningGoal[];
  dailyTargetType: DailyTargetType;
  dailyTargetValue: number;
  timezone: string | null;
  updatedAt: string;
};

export type LearnerPreferenceInput = {
  level: LearnerLevel;
  goal?: LearningGoal;
  focusAreas: LearningGoal[];
  dailyTargetType: DailyTargetType;
  dailyTargetValue: number;
  timezone?: string | null;
};

export type Bookmark = {
  id: number;
  contentType: ContentType;
  contentId: number;
  title: string;
  accessLabel: "FREE" | "PREMIUM";
  createdAt: string;
};

export type VocabularyReviewItem = {
  id: number;
  vocabularyItemId: number;
  word: string;
  meaning: string;
  dueDate: string;
  lastReviewResult: "REMEMBERED" | "MISSED" | null;
  nextReviewIntervalDays: number | null;
  reviewCount: number;
};

export type RecommendationItem = {
  contentType: ContentType;
  contentId: number;
  title: string;
  reason: string;
  priority: number;
  accessLabel: "FREE" | "PREMIUM";
  availableToLearner: boolean;
};

export type RecommendationResponse = {
  premiumActive: boolean;
  basicPlan: Record<string, unknown>;
  targetProgress: Record<string, unknown>;
  studyStreak: number;
  weakestSkill: string | null;
  items: RecommendationItem[];
};

export function getPreferences(token: string) {
  return apiRequest<LearnerPreference>(PHASE2_ENDPOINTS.preferences, { token });
}

export function savePreferences(token: string, body: LearnerPreferenceInput) {
  return apiRequest<LearnerPreference>(PHASE2_ENDPOINTS.preferences, {
    token,
    method: "PUT",
    body,
  });
}

export function saveOnboardingPreferences(token: string, body: LearnerPreferenceInput) {
  return apiRequest<LearnerPreference>(PHASE2_ENDPOINTS.preferences, {
    token,
    method: "PUT",
    body,
  });
}

export function listBookmarks(token: string) {
  return apiRequest<Bookmark[]>(PHASE2_ENDPOINTS.bookmarks, { token });
}

export function createBookmark(token: string, contentType: ContentType, contentId: number) {
  return apiRequest<Bookmark>(PHASE2_ENDPOINTS.bookmarks, {
    token,
    method: "POST",
    body: { contentType, contentId },
  });
}

export function deleteBookmark(token: string, id: number) {
  return apiRequest<void>(`${PHASE2_ENDPOINTS.bookmarks}/${id}`, { token, method: "DELETE" });
}

export function toggleVocabularyBookmark(token: string, vocabularyId: number) {
  return apiRequest<{ contentType: "VOCABULARY"; contentId: number; bookmarked: boolean }>(
    `/api/v1/me/vocabularies/${vocabularyId}/bookmark/toggle`,
    { token, method: "POST" },
  );
}

export function listVocabularyReview(token: string) {
  return apiRequest<VocabularyReviewItem[]>(PHASE2_ENDPOINTS.vocabularyReview, { token });
}

export function recordVocabularyReview(token: string, id: number, result: "REMEMBERED" | "MISSED") {
  return apiRequest<VocabularyReviewItem>(`${PHASE2_ENDPOINTS.vocabularyReview}/${id}/result`, {
    token,
    method: "POST",
    body: { result },
  });
}

export function getRecommendations(token: string) {
  return apiRequest<RecommendationResponse>(PHASE2_ENDPOINTS.recommendations, { token });
}

export function listActivities(token: string) {
  return apiRequest<LearningActivity[]>("/api/v1/me/activities", { token });
}
