import { apiRequest } from "./api";
import type { AccessLabel, PublishStatus } from "./admin-content-api";
import type { AttemptAnswer, AttemptResponse, Question } from "./practice-api";

export type QuizSkill = "VOCABULARY" | "GRAMMAR" | "LISTENING" | "READING" | "GENERAL";

export type QuizSummary = {
  id: number;
  title: string;
  skill: QuizSkill;
  topic: string | null;
  level: string | null;
  accessLabel: AccessLabel;
  publishStatus: PublishStatus;
};

export type Quiz = QuizSummary & {
  description: string | null;
  questions: Question[];
};

export type QuizFilters = {
  skill?: QuizSkill;
  topic?: string;
};

export function getQuizzes(token: string, filters: QuizFilters = {}) {
  const params = new URLSearchParams();

  if (filters.skill) {
    params.set("skill", filters.skill);
  }

  if (filters.topic) {
    params.set("topic", filters.topic);
  }

  const query = params.size ? `?${params.toString()}` : "";
  return apiRequest<QuizSummary[]>(`/api/v1/quizzes${query}`, { token });
}

export function getQuiz(token: string, id: number) {
  return apiRequest<Quiz>(`/api/v1/quizzes/${id}`, { token });
}

export function submitQuizAttempt(token: string, id: number, answers: AttemptAnswer[]) {
  return apiRequest<AttemptResponse>(`/api/v1/quizzes/${id}/attempts`, {
    method: "POST",
    token,
    body: { answers },
  });
}
