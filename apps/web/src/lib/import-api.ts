import { API_BASE_URL, ApiError, PHASE2_ENDPOINTS, apiRequest, handleUnauthorizedResponse } from "./api";
import type { AccessLabel } from "./admin-content-api";

export type ImportContentType = "VOCABULARY" | "GRAMMAR" | "LISTENING" | "READING" | "QUIZ";
export type ImportMode = "PARTIAL" | "STRICT";
export type ImportJobStatus = "PREVIEWED" | "CONFIRMED" | "PARTIALLY_IMPORTED" | "FAILED" | "CANCELLED";
export type ImportRowStatus = "VALID" | "INVALID";
export type DuplicateStatus = "NONE" | "DUPLICATE_IN_FILE" | "DUPLICATE_EXISTING_CONTENT";

export type ImportRowError = {
  fieldName: string | null;
  errorCode: string;
  message: string;
  severity: "ERROR" | "WARNING";
};

export type ImportPreviewRow = {
  id: number;
  rowNumber: number;
  status: ImportRowStatus;
  duplicateStatus: DuplicateStatus;
  payload: Record<string, unknown>;
  errors: ImportRowError[];
  warnings: string[];
};

export type ImportJobSummary = {
  id: number;
  contentType: ImportContentType;
  fileName: string;
  status: ImportJobStatus;
  totalRows: number;
  validRows: number;
  invalidRows: number;
  duplicateRows: number;
  successCount: number;
  failedCount: number;
  createdAt: string;
};

export type ImportPreviewResponse = {
  job: ImportJobSummary;
  rows: ImportPreviewRow[];
};

export type ImportConfirmResponse = {
  job: ImportJobSummary;
  createdDrafts: { contentType: string; contentId: number; accessLabel: AccessLabel }[];
  failedRows: ImportPreviewRow[];
};

export async function previewImport(token: string, contentType: ImportContentType, file: File) {
  const formData = new FormData();
  formData.append("contentType", contentType);
  formData.append("file", file);

  const response = await fetch(`${API_BASE_URL}${PHASE2_ENDPOINTS.importPreview}`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
    body: formData,
    cache: "no-store",
  });

  if (!response.ok) {
    if (response.status === 401) {
      handleUnauthorizedResponse(PHASE2_ENDPOINTS.importPreview);
    }

    let details: unknown;
    try {
      details = await response.json();
    } catch {
      details = await response.text();
    }
    throw new ApiError(`API request failed with status ${response.status}`, response.status, details);
  }

  return (await response.json()) as ImportPreviewResponse;
}

export function confirmImport(
  token: string,
  importJobId: number,
  importMode: ImportMode,
  accessLabel: AccessLabel,
  rowCorrections: { rowId: number; correctedPayload: Record<string, unknown> }[] = [],
) {
  return apiRequest<ImportConfirmResponse>(PHASE2_ENDPOINTS.importConfirm, {
    method: "POST",
    token,
    body: { importJobId, importMode, accessLabel, rowCorrections },
  });
}

export function listImportJobs(token: string) {
  return apiRequest<ImportJobSummary[]>(PHASE2_ENDPOINTS.importJobs, { token });
}
