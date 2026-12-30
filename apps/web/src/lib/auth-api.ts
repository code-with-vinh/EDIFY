import { API_BASE_URL, apiRequest, handleUnauthorizedResponse } from "./api";
import type { RoleCode } from "./auth";

export type UserProfile = {
  id: string;
  email: string;
  username: string;
  avatarUrl: string | null;
  roles: RoleCode[];
  emailVerified: boolean;
};

export type AuthResponse = {
  token: string;
  user: UserProfile;
};

export type RegisterInput = {
  email: string;
  username: string;
  password: string;
};

export type LoginInput = {
  emailOrUsername: string;
  password: string;
};

export function registerStudent(input: RegisterInput) {
  return apiRequest<AuthResponse>("/api/v1/auth/register", {
    method: "POST",
    body: input,
    credentials: "include",
  });
}

export function login(input: LoginInput) {
  return apiRequest<AuthResponse>("/api/v1/auth/login", {
    method: "POST",
    body: input,
    credentials: "include",
  });
}

export function refreshSession() {
  return apiRequest<AuthResponse>("/api/v1/auth/refresh", {
    method: "POST",
    credentials: "include",
  });
}

export function logout() {
  return apiRequest<void>("/api/v1/auth/logout", {
    method: "POST",
    credentials: "include",
  });
}

export function requestPasswordReset(email: string) {
  return apiRequest<void>("/api/v1/auth/password-reset", {
    method: "POST",
    body: { email },
  });
}

export function confirmPasswordReset(token: string, newPassword: string) {
  return apiRequest<void>("/api/v1/auth/password-reset/confirm", {
    method: "POST",
    body: { token, newPassword },
  });
}

export function verifyEmail(token: string) {
  return apiRequest<void>("/api/v1/auth/verify-email", {
    method: "POST",
    body: { token },
  });
}

export function getCurrentUser(token: string) {
  return apiRequest<UserProfile>("/api/v1/me", { token });
}

export function updateCurrentUser(token: string, input: { username: string }) {
  return apiRequest<UserProfile>("/api/v1/me", {
    token,
    method: "PATCH",
    body: input,
  });
}

export async function updateProfileAvatar(token: string, file: File) {
  const formData = new FormData();
  formData.append("file", file);

  const response = await fetch(`${API_BASE_URL}/api/v1/me/avatar/photo`, {
    method: "PATCH",
    headers: {
      Authorization: `Bearer ${token}`,
    },
    body: formData,
    cache: "no-store",
  });

  if (!response.ok) {
    if (response.status === 401) {
      handleUnauthorizedResponse("/api/v1/me/avatar/photo");
    }
    throw new Error(`Avatar upload failed with status ${response.status}`);
  }

  return (await response.json()) as UserProfile;
}
