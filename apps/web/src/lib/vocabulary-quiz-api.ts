import { apiRequest } from "./api";

export type VocabularyQuizDirection = "WORD_TO_MEANING" | "MEANING_TO_WORD" | "MIXED";
export type VocabularyQuizWordSource =
  | "NEW_WORDS"
  | "REVIEW_WORDS"
  | "BOOKMARKED_WORDS"
  | "LEARNED_WORDS"
  | "ALL_ACCESSIBLE_WORDS";
export type VocabularyQuizQuestionType = "WORD_TO_MEANING" | "MEANING_TO_WORD";
export type VocabularyQuizSessionStatus = "IN_PROGRESS" | "COMPLETED" | "CANCELLED" | "EXPIRED";

export type VocabularyQuizSettings = {
  direction: VocabularyQuizDirection;
  wordType?: string | null;
  level?: string | null;
  topic?: string | null;
  wordSource: VocabularyQuizWordSource;
  requestedCount: number;
};

export type VocabularyQuizOptions = {
  directions: VocabularyQuizDirection[];
  wordTypes: string[];
  levels: string[];
  topics: string[];
  wordSources: VocabularyQuizWordSource[];
  wordCounts: number[];
};

export type VocabularyQuizAvailableCount = {
  requestedCount: number;
  availableCount: number;
  canStart: boolean;
  message: string | null;
};

export type VocabularyQuizAnswerOption = {
  id: string;
  text: string;
};

export type VocabularyQuizQuestion = {
  id: number;
  vocabularyId: number;
  questionType: VocabularyQuizQuestionType;
  questionText: string;
  options: VocabularyQuizAnswerOption[];
  selectedOptionId: string | null;
  isCorrect: boolean | null;
  correctAnswer: string | null;
  orderIndex: number;
  answeredAt: string | null;
};

export type VocabularyQuizSession = {
  id: number;
  direction: VocabularyQuizDirection;
  wordType: string | null;
  level: string | null;
  topic: string | null;
  wordSource: VocabularyQuizWordSource;
  requestedCount: number;
  actualCount: number;
  status: VocabularyQuizSessionStatus;
  scorePercent: number | null;
  correctCount: number;
  wrongCount: number;
  originalSessionId: number | null;
  startedAt: string;
  completedAt: string | null;
  questions: VocabularyQuizQuestion[];
};

export type VocabularyQuizReviewItem = {
  questionId: number;
  vocabularyId: number;
  questionText: string;
  selectedAnswer: string | null;
  correctAnswer: string;
  correct?: boolean;
  isCorrect?: boolean;
  exampleSentence: string | null;
  explanation: string | null;
};

export type VocabularyQuizWrongWord = {
  vocabularyId: number;
  word: string;
  meaning: string | null;
  masteryScore: number | null;
  status: string | null;
};

export type VocabularyQuizResult = {
  session: VocabularyQuizSession;
  reviewItems: VocabularyQuizReviewItem[];
  wrongWords: VocabularyQuizWrongWord[];
  xpEarned?: number;
  nonLaEarned?: number;
};

export function getVocabularyQuizOptions(token: string) {
  return apiRequest<VocabularyQuizOptions>("/api/v1/me/vocabulary-quiz/options", { token });
}

export function getVocabularyQuizAvailableCount(token: string, body: VocabularyQuizSettings) {
  return apiRequest<VocabularyQuizAvailableCount>("/api/v1/me/vocabulary-quiz/available-count", {
    method: "POST",
    token,
    body,
  });
}

export function createVocabularyQuizSession(token: string, body: VocabularyQuizSettings) {
  return apiRequest<VocabularyQuizSession>("/api/v1/me/vocabulary-quiz/sessions", {
    method: "POST",
    token,
    body,
  });
}

export function getVocabularyQuizSession(token: string, sessionId: number) {
  return apiRequest<VocabularyQuizSession>(`/api/v1/me/vocabulary-quiz/sessions/${sessionId}`, { token });
}

export function saveVocabularyQuizAnswer(token: string, sessionId: number, questionId: number, selectedOptionId: string) {
  return apiRequest<VocabularyQuizSession>(
    `/api/v1/me/vocabulary-quiz/sessions/${sessionId}/questions/${questionId}/answer`,
    {
      method: "POST",
      token,
      body: { selectedOptionId },
    },
  );
}

export function submitVocabularyQuizSession(token: string, sessionId: number) {
  return apiRequest<VocabularyQuizResult>(`/api/v1/me/vocabulary-quiz/sessions/${sessionId}/submit`, {
    method: "POST",
    token,
  });
}

export function getVocabularyQuizResult(token: string, sessionId: number) {
  return apiRequest<VocabularyQuizResult>(`/api/v1/me/vocabulary-quiz/sessions/${sessionId}/result`, { token });
}

export function retryWrongVocabularyQuiz(
  token: string,
  sessionId: number,
  body: { direction?: VocabularyQuizDirection; includeAllWords?: boolean } = {},
) {
  return apiRequest<VocabularyQuizSession>(`/api/v1/me/vocabulary-quiz/sessions/${sessionId}/retry-wrong`, {
    method: "POST",
    token,
    body,
  });
}
