import { apiRequest } from "./api";
import type { AccessLabel } from "./admin-content-api";

export type PublishStatus = "DRAFT" | "PUBLISHED" | "ARCHIVED";

export type VocabularyItem = {
  id: number;
  lessonTitle: string;
  word: string;
  meaning: string | null;
  pronunciationText: string | null;
  exampleSentence: string | null;
  exampleSentenceMeaning: string | null;
  level: string;
  topic: string;
  learned: boolean;
  isLearned: boolean;
  isBookmarked: boolean;
  isAccessible: boolean;
  accessType: AccessLabel;
  accessLabel: AccessLabel;
  publishStatus: PublishStatus;
};

export type VocabularyFilters = {
  level?: string;
  topic?: string;
  learned?: boolean;
  accessType?: AccessLabel;
};

export type VocabularyPageFilters = VocabularyFilters & {
  page?: number;
  size?: number;
};

export type VocabularyPage = {
  content: VocabularyItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
};

export type VocabularyFilterOptions = {
  levels: string[];
  topics: string[];
};

export type FlashcardResponse = "KNOWN" | "UNKNOWN" | "ALREADY_KNOWN" | "NOT_KNOWN" | "EASY" | "HARD";
export type NewFlashcardResponse = "KNOWN" | "UNKNOWN";

export function normalizeFlashcardResponse(response: FlashcardResponse | null): NewFlashcardResponse | null {
  if (response === "KNOWN" || response === "ALREADY_KNOWN" || response === "EASY") {
    return "KNOWN";
  }
  if (response === "UNKNOWN" || response === "NOT_KNOWN" || response === "HARD") {
    return "UNKNOWN";
  }
  return null;
}

export type VocabularyFlashcardSource =
  | "NEW_WORDS"
  | "REVIEW_WORDS"
  | "BOOKMARKED_WORDS"
  | "LEARNED_WORDS"
  | "ALL_ACCESSIBLE_WORDS";

export type CreateVocabularySessionInput = {
  topic?: string;
  level?: string;
  wordCount: number;
  reviewMode?: boolean;
  wordSource?: VocabularyFlashcardSource;
};

export type VocabularySessionItem = {
  id: number;
  vocabularyId: number;
  word: string;
  meaning: string | null;
  pronunciationText: string | null;
  exampleSentence: string | null;
  topic: string | null;
  level: string | null;
  itemOrder: number;
  flipped: boolean;
  response: FlashcardResponse | null;
  answeredAt: string | null;
};

export type VocabularySession = {
  id: number;
  topic: string | null;
  level: string | null;
  requestedWordCount: number;
  actualWordCount: number;
  reviewMode: boolean;
  status: "IN_PROGRESS" | "COMPLETED" | "CANCELLED";
  startedAt: string;
  completedAt: string | null;
  items: VocabularySessionItem[];
  xpEarned?: number;
  nonLaEarned?: number;
};

export type VocabularySessionAvailability = {
  requestedWordCount: number;
  availableWordCount: number;
  canStart: boolean;
};

export function getVocabulary(token: string, filters: VocabularyFilters = {}) {
  const params = new URLSearchParams();

  if (filters.level) {
    params.set("level", filters.level);
  }

  if (filters.topic) {
    params.set("topic", filters.topic);
  }

  if (filters.learned !== undefined) {
    params.set("learned", String(filters.learned));
  }

  if (filters.accessType) {
    params.set("accessType", filters.accessType);
  }

  const query = params.size ? `?${params.toString()}` : "";
  return apiRequest<VocabularyItem[]>(`/api/v1/vocabulary${query}`, { token });
}

export function getVocabularyPage(token: string, filters: VocabularyPageFilters = {}) {
  const params = new URLSearchParams();

  if (filters.level) {
    params.set("level", filters.level);
  }

  if (filters.topic) {
    params.set("topic", filters.topic);
  }

  if (filters.learned !== undefined) {
    params.set("learned", String(filters.learned));
  }

  if (filters.accessType) {
    params.set("accessType", filters.accessType);
  }

  params.set("page", String(filters.page ?? 0));
  params.set("size", String(filters.size ?? 12));

  return apiRequest<VocabularyPage>(`/api/v1/vocabulary?${params.toString()}`, { token });
}

export function getVocabularyFilterOptions(token: string) {
  return apiRequest<VocabularyFilterOptions>("/api/v1/vocabulary/filters", { token });
}

export function markVocabularyLearned(token: string, id: number) {
  return apiRequest<void>(`/api/v1/vocabulary/${id}/learned`, {
    method: "POST",
    token,
  });
}

export function toggleVocabularyBookmark(token: string, id: number) {
  return apiRequest<{ contentType: "VOCABULARY"; contentId: number; bookmarked: boolean }>(
    `/api/v1/me/vocabularies/${id}/bookmark/toggle`,
    {
      method: "POST",
      token,
    },
  );
}

export function createVocabularySession(token: string, body: CreateVocabularySessionInput) {
  return apiRequest<VocabularySession>("/api/v1/me/vocabulary-sessions", {
    method: "POST",
    token,
    body,
  });
}

export function getVocabularySession(token: string, id: number) {
  return apiRequest<VocabularySession>(`/api/v1/me/vocabulary-sessions/${id}`, { token });
}

export function flipVocabularySessionItem(token: string, sessionId: number, itemId: number) {
  return apiRequest<VocabularySession>(`/api/v1/me/vocabulary-sessions/${sessionId}/items/${itemId}/flip`, {
    method: "POST",
    token,
  });
}

export function respondVocabularySessionItem(
  token: string,
  sessionId: number,
  itemId: number,
  response: NewFlashcardResponse,
) {
  return apiRequest<VocabularySession>(`/api/v1/me/vocabulary-sessions/${sessionId}/items/${itemId}/response`, {
    method: "POST",
    token,
    body: { response },
  });
}

export function completeVocabularySession(token: string, id: number) {
  return apiRequest<VocabularySession>(`/api/v1/me/vocabulary-sessions/${id}/complete`, {
    method: "POST",
    token,
  });
}
