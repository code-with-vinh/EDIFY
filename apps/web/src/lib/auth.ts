export type RoleCode = "STUDENT" | "STAFF" | "ADMIN";

const TOKEN_KEY = "edify.auth.token";
const ROLES_KEY = "edify.auth.roles";
const SESSION_COOKIE = "edify.session";
const ROLES_COOKIE = "edify.roles";

function writeCookie(name: string, value: string, maxAgeSeconds: number): void {
  document.cookie = `${name}=${encodeURIComponent(value)}; Max-Age=${maxAgeSeconds}; Path=/; SameSite=Lax`;
}

function clearCookie(name: string): void {
  document.cookie = `${name}=; Max-Age=0; Path=/; SameSite=Lax`;
}

function notifySessionChange(): void {
  if (typeof BroadcastChannel !== "undefined") {
    const channel = new BroadcastChannel("edify-session");
    channel.postMessage("changed");
    channel.close();
  }
  window.dispatchEvent(new Event("edify-session-change"));
  window.dispatchEvent(new Event("storage"));
}

export function getStoredToken(): string | null {
  if (typeof window === "undefined") {
    return null;
  }

  return window.localStorage.getItem(TOKEN_KEY);
}

export function storeSession(token: string, roles: RoleCode[]): void {
  if (typeof window === "undefined") {
    return;
  }

  window.localStorage.setItem(TOKEN_KEY, token);
  window.localStorage.setItem(ROLES_KEY, JSON.stringify(roles));
  writeCookie(SESSION_COOKIE, "signed-in", 60 * 60 * 24 * 7);
  writeCookie(ROLES_COOKIE, roles.join(","), 60 * 60 * 24 * 7);
  notifySessionChange();
}

export function clearSession(): void {
  if (typeof window === "undefined") {
    return;
  }

  window.localStorage.removeItem(TOKEN_KEY);
  window.localStorage.removeItem(ROLES_KEY);
  clearCookie(SESSION_COOKIE);
  clearCookie(ROLES_COOKIE);
  notifySessionChange();
}

export function expireSession(): void {
  if (typeof window === "undefined") {
    return;
  }

  clearSession();

  if (window.location.pathname !== "/login") {
    const next = `${window.location.pathname}${window.location.search}${window.location.hash}`;
    const query = next === "/" ? "" : `?next=${encodeURIComponent(next)}`;
    window.location.assign(`/login${query}`);
  }
}

export function getStoredRoles(): RoleCode[] {
  if (typeof window === "undefined") {
    return [];
  }

  const rawRoles = window.localStorage.getItem(ROLES_KEY);
  if (!rawRoles) {
    return [];
  }
  try {
    const parsed = JSON.parse(rawRoles);
    return Array.isArray(parsed) ? (parsed as RoleCode[]) : [];
  } catch {
    window.localStorage.removeItem(ROLES_KEY);
    return [];
  }
}

export function hasAnyRole(requiredRoles: RoleCode[]): boolean {
  return requiredRoles.some((role) => getStoredRoles().includes(role));
}

export function requireAnyRole(requiredRoles: RoleCode[]): void {
  if (!getStoredToken() || !hasAnyRole(requiredRoles)) {
    window.location.assign("/login");
  }
}

export function canAccessLearnerRoutes(): boolean {
  return hasAnyRole(["STUDENT"]);
}

export function canAccessStaffRoutes(): boolean {
  return hasAnyRole(["STAFF", "ADMIN"]);
}

export function canAccessAdminRoutes(): boolean {
  return hasAnyRole(["ADMIN"]);
}
