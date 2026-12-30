import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { apiRequest, SessionExpiredError } from "./api";
import { getStoredToken, storeSession } from "./auth";

function jsonResponse(status: number, body: unknown) {
  const text = JSON.stringify(body);
  return {
    ok: status >= 200 && status < 300,
    status,
    json: vi.fn().mockResolvedValue(body),
    text: vi.fn().mockResolvedValue(text),
  } as unknown as Response;
}

function emptyResponse(status: number) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: vi.fn().mockRejectedValue(new Error("No JSON")),
    text: vi.fn().mockResolvedValue(""),
  } as unknown as Response;
}

describe("apiRequest session expiry handling", () => {
  beforeEach(() => {
    window.localStorage.clear();
    vi.stubGlobal("fetch", vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    window.localStorage.clear();
    window.history.replaceState({}, "", "/");
  });

  it("refreshes an expired access token and retries the original request", async () => {
    storeSession("expired-token", ["STUDENT"]);
    vi.mocked(fetch)
      .mockResolvedValueOnce(emptyResponse(401))
      .mockResolvedValueOnce(jsonResponse(200, { token: "fresh-token", user: { roles: ["STUDENT"] } }))
      .mockResolvedValueOnce(jsonResponse(200, { ok: true }));

    await expect(apiRequest<{ ok: boolean }>("/api/v1/me/dashboard", { token: "expired-token" }))
      .resolves.toEqual({ ok: true });

    expect(fetch).toHaveBeenCalledTimes(3);
    expect(getStoredToken()).toBe("fresh-token");
  });

  it("clears the session and redirects to login when refresh also expires", async () => {
    window.history.replaceState({}, "", "/login");
    storeSession("expired-token", ["STUDENT"]);
    vi.mocked(fetch)
      .mockResolvedValueOnce(emptyResponse(401))
      .mockResolvedValueOnce(emptyResponse(401));

    await expect(apiRequest("/api/v1/me/dashboard", { token: "expired-token" }))
      .rejects.toBeInstanceOf(SessionExpiredError);

    expect(getStoredToken()).toBeNull();
  });

  it("clears the session and redirects to login when a request returns 403 Forbidden", async () => {
    window.history.replaceState({}, "", "/login");
    storeSession("valid-token-but-forbidden", ["STUDENT"]);
    vi.mocked(fetch).mockResolvedValueOnce(emptyResponse(403));

    await expect(apiRequest("/api/v1/me/dashboard", { token: "valid-token-but-forbidden" }))
      .rejects.toThrow("API request failed with status 403");

    expect(getStoredToken()).toBeNull();
  });
});
