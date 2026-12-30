import { apiRequest } from "./api";
import type { LearnerLevel } from "./personalization-api";

export type PlacementSkill = "VOCABULARY" | "GRAMMAR" | "READING" | "LISTENING";
export type PlacementQuestionType = "MULTIPLE_CHOICE" | "CLOZE" | "READING_MCQ" | "LISTENING_MCQ";
export type PlacementSessionStatus = "IN_PROGRESS" | "COMPLETED" | "ABANDONED";

export type PlacementQuestion = {
  id: string;
  skill: PlacementSkill;
  level: LearnerLevel;
  type: PlacementQuestionType;
  question: string;
  passage: string | null;
  audioUrl: string | null;
  audioDurationSec: number | null;
  options: string[];
  estimatedTimeSec: number;
};

export type PlacementProgress = {
  currentSkill: PlacementSkill | null;
  completedSkills: PlacementSkill[];
  answeredQuestions: number;
  maximumQuestions: number;
  estimatedLevelSoFar: LearnerLevel;
};

export type PlacementSkillResult = {
  skill: PlacementSkill;
  level: LearnerLevel;
  confidence: number;
  questionCount: number;
};

export type PlacementReviewItem = {
  questionId: string;
  skill: PlacementSkill;
  level: LearnerLevel;
  type: PlacementQuestionType;
  question: string;
  passage: string | null;
  audioUrl: string | null;
  audioDurationSec: number | null;
  transcript: string | null;
  options: string[];
  selectedAnswer: string;
  correctAnswer: string;
  correct: boolean;
  explanation: string;
  timeSpentMs: number;
};

export type PlacementResult = {
  overallLevel: LearnerLevel;
  skillLevels: PlacementSkillResult[];
  confidence: number;
  weakSkills: PlacementSkill[];
  recommendedPath: string;
  nextGameArea: string;
  completedAt: string;
  retakeEligible: boolean;
  nextRetakeAt: string;
  reviewItems: PlacementReviewItem[];
};

export type PlacementSession = {
  sessionId: string;
  status: PlacementSessionStatus;
  nextQuestion: PlacementQuestion | null;
  progress: PlacementProgress;
  result: PlacementResult | null;
};

export type PlacementAnswerResponse = {
  correct: boolean;
  explanation: string;
  transcript: string | null;
  session: PlacementSession;
};

export type PlacementContentStatus = "DRAFT" | "ACTIVE" | "ARCHIVED";
export type PlacementQuestionAdmin = PlacementQuestion & {
  passageId: string | null;
  audioId: string | null;
  answer: string;
  explanation: string;
  difficulty: number;
  tags: string[];
  status: PlacementContentStatus;
};

export type PlacementQuestionInput = {
  id: string;
  skill: PlacementSkill;
  level: LearnerLevel;
  type: PlacementQuestionType;
  passageId?: string | null;
  audioId?: string | null;
  question: string;
  options: string[];
  answer: string;
  explanation: string;
  difficulty: number;
  tags: string[];
  estimatedTimeSec: number;
};

export type PlacementPassage = {
  id: string;
  level: LearnerLevel;
  title: string;
  content: string;
  source: string | null;
};

export type PlacementAudio = {
  id: string;
  level: LearnerLevel;
  title: string;
  audioUrl: string;
  transcript: string;
  source: string | null;
  credit: string | null;
  durationSec: number;
};

export function startPlacement(token: string, selfEstimatedLevel?: LearnerLevel | null) {
  return apiRequest<PlacementSession>("/api/v1/me/placement/sessions", {
    token,
    method: "POST",
    body: selfEstimatedLevel ? { selfEstimatedLevel } : {},
  });
}

export function getCurrentPlacement(token: string) {
  return apiRequest<PlacementSession>("/api/v1/me/placement/sessions/current", { token });
}

export function answerPlacement(
  token: string,
  sessionId: string,
  questionId: string,
  selectedAnswer: string,
  timeSpentMs: number,
) {
  return apiRequest<PlacementAnswerResponse>(`/api/v1/me/placement/sessions/${sessionId}/answers`, {
    token,
    method: "POST",
    body: { questionId, selectedAnswer, timeSpentMs },
  });
}

export function retakePlacement(token: string) {
  return apiRequest<PlacementSession>("/api/v1/me/placement/retake", { token, method: "POST" });
}

export function listPlacementQuestions(token: string) {
  return apiRequest<PlacementQuestionAdmin[]>("/api/v1/staff/placement/questions", { token });
}

export function createPlacementQuestion(token: string, body: PlacementQuestionInput) {
  return apiRequest<PlacementQuestionAdmin>("/api/v1/staff/placement/questions", { token, method: "POST", body });
}

export function updatePlacementQuestion(token: string, id: string, body: PlacementQuestionInput) {
  return apiRequest<PlacementQuestionAdmin>(`/api/v1/staff/placement/questions/${id}`, {
    token,
    method: "PUT",
    body,
  });
}

export function listPlacementPassages(token: string) {
  return apiRequest<PlacementPassage[]>("/api/v1/staff/placement/passages", { token });
}

export function savePlacementPassage(token: string, body: PlacementPassage) {
  return apiRequest<PlacementPassage>(`/api/v1/staff/placement/passages/${body.id}`, {
    token,
    method: "PUT",
    body,
  });
}

export function listPlacementAudios(token: string) {
  return apiRequest<PlacementAudio[]>("/api/v1/staff/placement/audios", { token });
}

export function savePlacementAudio(token: string, body: PlacementAudio) {
  return apiRequest<PlacementAudio>(`/api/v1/staff/placement/audios/${body.id}`, {
    token,
    method: "PUT",
    body,
  });
}

export function activatePlacementQuestion(token: string, id: string) {
  return apiRequest<PlacementQuestionAdmin>(`/api/v1/admin/placement/questions/${id}/activate`, { token, method: "POST" });
}

export function archivePlacementQuestion(token: string, id: string) {
  return apiRequest<PlacementQuestionAdmin>(`/api/v1/admin/placement/questions/${id}/archive`, { token, method: "POST" });
}
