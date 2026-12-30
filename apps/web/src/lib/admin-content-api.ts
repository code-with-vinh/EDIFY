import { apiRequest } from "./api";
import type { RoleCode } from "./auth";
import type { Question } from "./practice-api";
import type { QuizSkill } from "./quiz-api";

export type PublishStatus = "DRAFT" | "PUBLISHED" | "ARCHIVED";
export type AccessLabel = "FREE" | "PREMIUM";
export type AdminContentType = "vocabulary" | "grammar" | "listening" | "reading" | "quiz";

export type AnswerOptionContentInput = {
  label: string;
  text: string;
  correct: boolean;
};

export type QuestionContentInput = {
  prompt: string;
  skill?: QuizSkill;
  topic?: string;
  explanation?: string;
  options: AnswerOptionContentInput[];
};

export type VocabularyContentPayload = {
  lessonTitle: string;
  word: string;
  meaning: string;
  pronunciationText?: string;
  exampleSentence?: string;
  exampleSentenceMeaning?: string;
  level: string;
  topic: string;
  accessLabel?: AccessLabel;
};

export type GrammarContentPayload = {
  title: string;
  level: string;
  topic: string;
  explanationBlocks: string[];
  examples: string[];
  questions: QuestionContentInput[];
  accessLabel?: AccessLabel;
};

export type ListeningContentPayload = {
  title: string;
  level: string;
  topic: string;
  audioUrl: string;
  transcript: string;
  questions: QuestionContentInput[];
  accessLabel?: AccessLabel;
};

export type ReadingContentPayload = {
  title: string;
  level: string;
  topic: string;
  passageContent: string;
  questions: QuestionContentInput[];
  accessLabel?: AccessLabel;
};

export type QuizContentPayload = {
  title: string;
  skill: QuizSkill;
  topic?: string;
  level?: string;
  description?: string;
  questions: QuestionContentInput[];
  accessLabel?: AccessLabel;
};

export type AdminContentPayload =
  | VocabularyContentPayload
  | GrammarContentPayload
  | ListeningContentPayload
  | ReadingContentPayload
  | QuizContentPayload;

export type AdminContentItem = {
  id: number;
  title?: string;
  lessonTitle?: string;
  word?: string;
  meaning?: string;
  pronunciationText?: string | null;
  exampleSentence?: string | null;
  exampleSentenceMeaning?: string | null;
  level?: string | null;
  topic?: string | null;
  skill?: QuizSkill;
  description?: string | null;
  explanationBlocks?: string[];
  examples?: string[];
  audioUrl?: string | null;
  transcript?: string | null;
  passageContent?: string | null;
  questions?: Question[];
  completed?: boolean;
  learned?: boolean;
  publishStatus: PublishStatus;
  accessLabel?: AccessLabel;
};

export type PublishResponse = {
  id: number;
  contentType: AdminContentType;
  publishStatus: PublishStatus;
};

export type PublishAllResponse = {
  publishedCount: number;
  deletedInvalidCount: number;
  published: PublishResponse[];
  deletedInvalidIds: number[];
};

export function canManageDrafts(roles: RoleCode[]) {
  return roles.includes("STAFF") || roles.includes("ADMIN");
}

export function canPublishContent(roles: RoleCode[]) {
  return roles.includes("ADMIN");
}

export function getAdminContent(token: string, type: AdminContentType) {
  return apiRequest<AdminContentItem[]>(`/api/v1/admin/${type}`, { token });
}

export function createAdminContent(token: string, type: AdminContentType, payload: AdminContentPayload) {
  return apiRequest<AdminContentItem>(`/api/v1/admin/${type}`, {
    method: "POST",
    token,
    body: payload,
  });
}

export function updateAdminContent(token: string, type: AdminContentType, id: number, payload: AdminContentPayload) {
  return apiRequest<AdminContentItem>(`/api/v1/admin/${type}/${id}`, {
    method: "PUT",
    token,
    body: payload,
  });
}

export function publishContent(token: string, type: AdminContentType, id: number) {
  return apiRequest<PublishResponse>(`/api/v1/admin/content/${type}/${id}/publish`, {
    method: "POST",
    token,
  });
}

export function publishAllContent(token: string, type: AdminContentType) {
  return apiRequest<PublishAllResponse>(`/api/v1/admin/content/${type}/publish-all`, {
    method: "POST",
    token,
  });
}

export function archiveContent(token: string, type: AdminContentType, id: number) {
  return apiRequest<void>(`/api/v1/admin/content/${type}/${id}`, {
    method: "DELETE",
    token,
  });
}
