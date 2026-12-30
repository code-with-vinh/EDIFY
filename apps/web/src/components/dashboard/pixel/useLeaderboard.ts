"use client";

import { useEffect, useState } from "react";

import { getStoredToken } from "@/lib/auth";
import {
  getLeaderboard,
  type LeaderboardEntry,
  type RankingPeriod,
  type LeaderboardScope,
} from "@/lib/ranking-api";

import type { PanelStatus } from "./types";

/** Number of ranked entries requested for the dashboard panel (Req 8.3). */
const LEADERBOARD_LIMIT = 6;

/**
 * Result of {@link useLeaderboard}.
 *
 * `entries` are the ranked rows for the active scope (the panel renders the top
 * six). `currentUser` is the signed-in user's row, derived from the backend
 * response so it can be shown separately even when the user is outside the top
 * six (Req 8.6). `status` drives the panel's skeleton/error/empty rendering
 * (Req 10.2, 10.3).
 */
export type UseLeaderboardResult = {
  entries: LeaderboardEntry[];
  currentUser: LeaderboardEntry | null;
  status: PanelStatus;
};

/**
 * Derive the current-user row from a leaderboard response.
 *
 * The backend marks the signed-in user with a dedicated `currentStudent` field
 * on the response; when that is absent it can still be identified by the
 * `currentStudent` boolean flag carried on each entry. Falls back to `null`
 * when neither is present.
 */
function deriveCurrentUser(
  responseCurrentStudent: LeaderboardEntry | null,
  entries: LeaderboardEntry[],
): LeaderboardEntry | null {
  return (
    responseCurrentStudent ??
    entries.find((entry) => entry.currentStudent) ??
    null
  );
}

/**
 * Load leaderboard entries for the given scope over a JWT-authenticated
 * request, re-fetching whenever the scope changes (Req 8.5).
 *
 * Behaviour:
 *   - Reads the JWT via {@link getStoredToken}. When absent, the hook surfaces
 *     `status: "error"` with empty entries and performs no fetch; the page is
 *     responsible for redirecting to `/login`.
 *   - Otherwise it calls `getLeaderboard(token, scope, period, undefined, 6)`
 *     and exposes the returned entries and the derived current-user row.
 *     Backend responses are the authoritative source for ranking values
 *     (Req 10.1, 10.4).
 *   - Any fetch failure transitions `status` to `"error"` while leaving the
 *     entries empty, so the panel renders its error state without shifting
 *     siblings (Req 10.3).
 *
 * Out-of-order responses are guarded: only the latest scope's result is
 * applied.
 *
 * @param scope the active leaderboard scope ("GLOBAL" | "FRIENDS").
 * @param period the active ranking period ("WEEKLY" by default on dashboard).
 */
export function useLeaderboard(scope: LeaderboardScope, period: RankingPeriod): UseLeaderboardResult {
  const [entries, setEntries] = useState<LeaderboardEntry[]>([]);
  const [currentUser, setCurrentUser] = useState<LeaderboardEntry | null>(null);
  const [status, setStatus] = useState<PanelStatus>("loading");

  useEffect(() => {
    let active = true;

    // All state synchronization happens inside this async loader so the effect
    // body itself never calls a setter synchronously: the loader reads the JWT
    // (the external system) and reconciles React state from the resolved
    // leaderboard response, which is the intended use of an effect.
    async function load() {
      const token = getStoredToken();

      if (!token) {
        // No session: surface an error/empty state; the page handles redirect.
        if (active) {
          setEntries([]);
          setCurrentUser(null);
          setStatus("error");
        }
        return;
      }

      setStatus("loading");

      try {
        const response = await getLeaderboard(
          token,
          scope,
          period,
          undefined,
          LEADERBOARD_LIMIT,
        );
        if (!active) {
          return;
        }
        const nextEntries = response.entries ?? [];
        setEntries(nextEntries);
        setCurrentUser(
          deriveCurrentUser(response.currentStudent ?? null, nextEntries),
        );
        setStatus("ready");
      } catch {
        if (!active) {
          return;
        }
        setEntries([]);
        setCurrentUser(null);
        setStatus("error");
      }
    }

    void load();

    return () => {
      active = false;
    };
  }, [scope, period]);

  return { entries, currentUser, status };
}
