import { apiRequest } from "./api";
import type { AccessLabel, PublishStatus } from "./admin-content-api";
import type { Question } from "./practice-api";

export type GrammarLessonSummary = {
  id: number;
  title: string;
  level: string;
  topic: string;
  completed: boolean;
  accessLabel: AccessLabel;
  publishStatus: PublishStatus;
};

export type GrammarLesson = GrammarLessonSummary & {
  explanationBlocks: string[];
  examples: string[];
  questions: Question[];
};

export function getGrammarLessons(token: string) {
  return apiRequest<GrammarLessonSummary[]>("/api/v1/grammar-lessons", { token });
}

export function getGrammarLesson(token: string, id: number) {
  return apiRequest<GrammarLesson>(`/api/v1/grammar-lessons/${id}`, { token });
}

export function completeGrammarLesson(token: string, id: number) {
  return apiRequest<{ xpEarned: number; nonLaEarned: number }>(`/api/v1/grammar-lessons/${id}/complete`, {
    method: "POST",
    token,
  });
}
