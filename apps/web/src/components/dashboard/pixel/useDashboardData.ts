"use client";

import { useEffect, useMemo, useState } from "react";

import { getCurrentUser, type UserProfile } from "@/lib/auth-api";
import { getStoredToken } from "@/lib/auth";
import { getDashboard, type DashboardResponse } from "@/lib/progress-api";

import { assembleDashboardViewModel, DEFAULT_WEEKDAY_LABELS } from "./selectors";
import type { DashboardViewModel, PanelStatus } from "./types";

/**
 * Result of {@link useDashboardData}.
 *
 * `data` is the assembled, panel-ready {@link DashboardViewModel} (or `null`
 * until a successful load). `status` drives per-panel skeleton/error rendering
 * (Req 10.2, 10.3). The raw backend responses are also surfaced for panels that
 * need fields outside the view model (e.g. the avatar equipment / username),
 * keeping backend responses authoritative over the JWT-authenticated request
 * (Req 10.4).
 */
export type UseDashboardDataResult = {
  data: DashboardViewModel | null;
  status: PanelStatus;
  /** Raw `GET /api/v1/me/dashboard` response, or `null` until loaded. */
  dashboard: DashboardResponse | null;
  /** Raw `GET /api/v1/me` profile, or `null` until loaded. */
  profile: UserProfile | null;
};

/**
 * Load the dashboard view model from the backend over a JWT-authenticated
 * request.
 *
 * Behaviour:
 *   - Reads the JWT via {@link getStoredToken}. When absent, the hook surfaces
 *     `status: "error"` with empty data and performs no fetch; the page is
 *     responsible for redirecting to `/login`.
 *   - Otherwise it calls `getDashboard(token)` and `getCurrentUser(token)` in
 *     parallel (the existing dashboard pattern) and assembles the view model
 *     via {@link assembleDashboardViewModel}. Backend responses are treated as
 *     the authoritative source for streak, level, XP, resource, and avatar
 *     values (Req 10.1, 10.4).
 *   - Any fetch failure transitions `status` to `"error"` while leaving `data`
 *     `null`, so the affected panels render their error state without shifting
 *     siblings (Req 10.3).
 *
 * Weekday labels are injected so locale resolution stays the caller's
 * responsibility; the page can re-localize by passing locale-resolved labels.
 *
 * @param weekdayLabels length-7 locale-resolved weekday labels in render order;
 *   defaults to the Vietnamese set.
 */
export function useDashboardData(
  weekdayLabels: readonly string[] = DEFAULT_WEEKDAY_LABELS,
): UseDashboardDataResult {
  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [status, setStatus] = useState<PanelStatus>("loading");

  useEffect(() => {
    let active = true;

    // All state synchronization happens inside this async loader so the effect
    // body itself never calls a setter synchronously: the loader reads the JWT
    // (the external system) and reconciles React state from the resolved
    // backend responses, which is the intended use of an effect.
    async function load() {
      const token = getStoredToken();

      if (!token) {
        // No session: surface an error/empty state; the page handles redirect.
        if (active) {
          setDashboard(null);
          setProfile(null);
          setStatus("error");
        }
        return;
      }

      setStatus("loading");

      try {
        const [dashboardResponse, profileResponse] = await Promise.all([
          getDashboard(token),
          getCurrentUser(token),
        ]);
        if (!active) {
          return;
        }
        setDashboard(dashboardResponse);
        setProfile(profileResponse);
        setStatus("ready");
      } catch {
        if (!active) {
          return;
        }
        setDashboard(null);
        setProfile(null);
        setStatus("error");
      }
    }

    void load();

    return () => {
      active = false;
    };
  }, []);

  const data = useMemo(
    () =>
      dashboard && profile
        ? assembleDashboardViewModel(dashboard, profile, weekdayLabels)
        : null,
    [dashboard, profile, weekdayLabels],
  );

  return { data, status, dashboard, profile };
}
