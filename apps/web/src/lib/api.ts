import { expireSession, storeSession, type RoleCode } from "./auth";

export type VocabularyTerm = {
  id: number;
  word: string;
  phonetic: string;
  partOfSpeech: string;
  level: string;
  meaningVi: string;
  exampleSentence: string;
  exampleMeaningVi: string;
  topic: string;
};

export type PracticeQuestion = {
  id: number;
  skill: "READING" | "LISTENING";
  title: string;
  prompt: string;
  passage?: string;
  audioUrl?: string;
  difficulty: string;
  explanation: string;
  correctOptionKey: string;
  options: { key: string; text: string }[];
};

export type ProgressOverview = {
  vocabularyTotal: number;
  readingQuestionTotal: number;
  listeningQuestionTotal: number;
  weeklyTarget: number;
  currentStreakDays: number;
  activeLearningPath: string;
  targetLevel: string;
};

const PRODUCTION_API_BASE_URL = "https://api.edify.io.vn";

function resolveApiBaseUrl() {
  const configured = process.env.NEXT_PUBLIC_API_BASE_URL ?? process.env.NEXT_PUBLIC_API_URL;
  if (!configured) {
    return PRODUCTION_API_BASE_URL;
  }

  if (process.env.NODE_ENV === "production" && configured.includes("localhost")) {
    return PRODUCTION_API_BASE_URL;
  }

  return configured;
}

export const API_BASE_URL = resolveApiBaseUrl();

export const PHASE2_ENDPOINTS = {
  subscriptionPlans: "/api/v1/subscription/plans",
  createSepayPayment: "/api/v1/payments/sepay/create",
  currentSubscription: "/api/v1/me/subscription",
  paymentHistory: "/api/v1/me/payments",
  preferences: "/api/v1/me/preferences",
  bookmarks: "/api/v1/me/bookmarks",
  recommendations: "/api/v1/me/recommendations",
  vocabularyReview: "/api/v1/me/vocabulary-review",
  importPreview: "/api/v1/staff/import/preview",
  importConfirm: "/api/v1/staff/import/confirm",
  importJobs: "/api/v1/staff/import/jobs",
  adminPaymentOrders: "/api/v1/admin/payments/orders",
  adminSubscriptions: "/api/v1/admin/subscriptions",
} as const;

export type ApiRequestOptions = Omit<RequestInit, "body"> & {
  token?: string | null;
  body?: unknown;
  next?: { revalidate?: number };
};

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
    public readonly details?: unknown,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

export class SessionExpiredError extends ApiError {
  constructor() {
    super("Your session has expired. Please sign in again.", 401, { code: "SESSION_EXPIRED" });
    this.name = "SessionExpiredError";
  }
}

async function refreshAccessToken(): Promise<string | null> {
  try {
    const refreshResponse = await apiRequest<{ token: string; user: { roles: RoleCode[] } }>(
      "/api/v1/auth/refresh",
      {
        method: "POST",
        credentials: "include",
      },
    );
    storeSession(refreshResponse.token, refreshResponse.user.roles);
    return refreshResponse.token;
  } catch {
    expireSession();
    return null;
  }
}

export function handleUnauthorizedResponse(path?: string): never {
  if (!path?.includes("/api/v1/auth/")) {
    expireSession();
  }
  throw new SessionExpiredError();
}

export async function apiRequest<T>(
  path: string,
  { token, body, headers, ...init }: ApiRequestOptions = {},
): Promise<T> {
  const isFormData = typeof FormData !== "undefined" && body instanceof FormData;
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers: {
      Accept: "application/json",
      ...(body === undefined || isFormData ? {} : { "Content-Type": "application/json" }),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
    body: body === undefined ? undefined : isFormData ? body : JSON.stringify(body),
    cache: init.cache ?? "no-store",
  });

  if (!response.ok) {
    if (response.status === 401 && !path.includes("/auth/")) {
      const refreshedToken = await refreshAccessToken();
      if (refreshedToken) {
        return apiRequest<T>(path, {
          ...init,
          headers,
          body,
          token: refreshedToken,
        });
      }

      throw new SessionExpiredError();
    }

    if (response.status === 401 && path.includes("/api/v1/auth/refresh")) {
      handleUnauthorizedResponse(path);
    }

    if (response.status === 403) {
      expireSession();
    }

    let details: unknown;
    let message: string;

    if (response.status >= 500) {
      // Server errors: mask details to prevent leaking internals
      message = "An unexpected server error occurred. Please try again later.";
      details = { code: "SERVER_ERROR" };
    } else {
      // Client errors (4xx): preserve details for user feedback
      try {
        details = await response.json();
      } catch {
        details = await response.text();
      }
      message = `API request failed with status ${response.status}`;
    }

    throw new ApiError(message, response.status, details);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  // Some successful endpoints intentionally return an empty 200 response
  // (for example, password-reset requests). Parsing an empty body as JSON
  // throws even though the request itself succeeded.
  const responseText = await response.text();
  if (!responseText.trim()) {
    return undefined as T;
  }

  return JSON.parse(responseText) as T;
}

async function getJson<T>(path: string): Promise<T> {
  return apiRequest<T>(path, { next: { revalidate: 0 } });
}

export async function getDashboardData() {
  const [vocabulary, reading, listening, progress] = await Promise.all([
    getJson<VocabularyTerm[]>("/api/v1/vocabulary"),
    getJson<PracticeQuestion[]>("/api/v1/practice/reading"),
    getJson<PracticeQuestion[]>("/api/v1/practice/listening"),
    getJson<ProgressOverview>("/api/v1/progress/overview"),
  ]);

  return { vocabulary, reading, listening, progress };
}
