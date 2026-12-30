import { apiRequest } from "./api";
import type { AccessLabel, PublishStatus } from "./admin-content-api";

export type LessonSummary = {
  id: number;
  title: string;
  level: string;
  topic: string;
  completed: boolean;
  accessLabel: AccessLabel;
  publishStatus: PublishStatus;
};

export type AnswerOption = {
  id: number;
  label: string;
  text: string;
};

export type Question = {
  id: number;
  prompt: string;
  explanation: string | null;
  options: AnswerOption[];
};

export type ListeningLesson = LessonSummary & {
  audioUrl: string | null;
  transcript: string;
  questions: Question[];
};

export type ReadingLesson = LessonSummary & {
  passageContent: string;
  questions: Question[];
};

export type AttemptFeedback = {
  questionId: number;
  selectedOptionId: number;
  correctOptionId: number;
  correct: boolean;
};

export type AttemptResponse = {
  attemptId: string;
  totalQuestions: number;
  correctAnswers: number;
  scorePercent: number;
  feedback: AttemptFeedback[];
  xpEarned?: number;
  nonLaEarned?: number;
};

export type AttemptAnswer = {
  questionId: number;
  answerOptionId: number;
};

type PracticeKind = "listening" | "reading";

function lessonBase(kind: PracticeKind) {
  return kind === "listening" ? "/api/v1/listening-lessons" : "/api/v1/reading-lessons";
}

export function getPracticeLessons(token: string, kind: PracticeKind) {
  return apiRequest<LessonSummary[]>(lessonBase(kind), { token });
}

export function getListeningLesson(token: string, id: number) {
  return apiRequest<ListeningLesson>(`${lessonBase("listening")}/${id}`, { token });
}

export function getReadingLesson(token: string, id: number) {
  return apiRequest<ReadingLesson>(`${lessonBase("reading")}/${id}`, { token });
}

export function submitPracticeAttempt(token: string, kind: PracticeKind, id: number, answers: AttemptAnswer[]) {
  return apiRequest<AttemptResponse>(`${lessonBase(kind)}/${id}/attempts`, {
    method: "POST",
    token,
    body: { answers },
  });
}
