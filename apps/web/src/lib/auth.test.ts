import { afterEach, describe, expect, it } from "vitest";

import {
  clearSession,
  getStoredRoles,
  getStoredToken,
  hasAnyRole,
  storeSession,
} from "./auth";

afterEach(() => {
  window.localStorage.clear();
});

describe("auth session storage", () => {
  it("returns null token and empty roles when nothing is stored", () => {
    expect(getStoredToken()).toBeNull();
    expect(getStoredRoles()).toEqual([]);
  });

  it("stores and reads back the token and roles", () => {
    storeSession("jwt-123", ["STUDENT"]);
    expect(getStoredToken()).toBe("jwt-123");
    expect(getStoredRoles()).toEqual(["STUDENT"]);
  });

  it("clears the session", () => {
    storeSession("jwt-123", ["ADMIN"]);
    clearSession();
    expect(getStoredToken()).toBeNull();
    expect(getStoredRoles()).toEqual([]);
  });

  it("returns empty roles when the stored value is corrupt", () => {
    window.localStorage.setItem("edify.auth.roles", "{not-json");
    expect(getStoredRoles()).toEqual([]);
  });

  it("evaluates role membership", () => {
    storeSession("jwt-123", ["STAFF", "ADMIN"]);
    expect(hasAnyRole(["ADMIN"])).toBe(true);
    expect(hasAnyRole(["STUDENT"])).toBe(false);
  });
});
