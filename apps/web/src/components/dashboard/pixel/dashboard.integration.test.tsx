import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import type { UserProfile } from "@/lib/auth-api";
import type { DashboardResponse } from "@/lib/progress-api";
import type { LeaderboardResponse, RankingSummary } from "@/lib/ranking-api";

/**
 * Integration tests for the fully assembled pixel dashboard
 * (`dashboard/page.tsx`).
 *
 * The page renders inside the shared `AppShell`, so the header (brand,
 * navigation with the Study / My learning dropdowns, account actions) is the
 * same component used by every other page. These tests render the real page
 * with its data layer (`@/lib/*`) and the Next.js router mocked, exercising the
 * genuine wiring: AppShell chrome → LanguageProvider → PixelDashboardShell
 * (toolbar language switcher + three columns), all panels driven by
 * `useDashboardData` / `useLeaderboard`. The i18n persistence layer
 * (`localStorage["edify.lang"]`) is intentionally left un-mocked so the
 * language switch and its persistence are tested end-to-end against real
 * storage.
 *
 * Coverage:
 *   - Three-column dashboard with every panel + the shared header present
 *     (Req 1.1, 1.2, 1.3).
 *   - A language switch re-renders titles/skill labels/weekdays/hint/scope into
 *     English and reverts to Vietnamese (Req 12.4, 12.5).
 *   - The chosen language persists across a simulated remount (Req 12.6).
 *   - Loading and error states preserve the layout: every panel frame stays
 *     present (Req 10.2, 10.3).
 */

// ---------------------------------------------------------------------------
// Mocks: Next.js router + the shared AppShell + dashboard data layer.
// ---------------------------------------------------------------------------

const routerPush = vi.fn();
const routerReplace = vi.fn();

vi.mock("next/navigation", () => ({
  useRouter: () => ({
    push: routerPush,
    replace: routerReplace,
    prefetch: vi.fn(),
    back: vi.fn(),
    forward: vi.fn(),
    refresh: vi.fn(),
  }),
  usePathname: () => "/dashboard",
}));

// A signed-in STUDENT so AppShell renders the learner header (incl. dropdowns).
vi.mock("@/lib/auth", () => ({
  getStoredToken: () => "test-token",
  getStoredRoles: () => ["STUDENT"],
  clearSession: vi.fn(),
}));

const getDashboardMock = vi.fn();
const getCurrentUserMock = vi.fn();
const getAvatarMock = vi.fn();
const getLeaderboardMock = vi.fn();
const getRankingSummaryMock = vi.fn();

vi.mock("@/lib/progress-api", () => ({
  getDashboard: (token: string) => getDashboardMock(token),
}));

vi.mock("@/lib/auth-api", () => ({
  getCurrentUser: (token: string) => getCurrentUserMock(token),
}));

vi.mock("@/lib/avatar-api", () => ({
  getAvatar: (token: string) => getAvatarMock(token),
}));

vi.mock("@/lib/ranking-api", () => ({
  getLeaderboard: (...args: unknown[]) => getLeaderboardMock(...args),
  getRankingSummary: (...args: unknown[]) => getRankingSummaryMock(...args),
}));

// Imported after the mocks are registered so the page picks up the mocks.
import DashboardPage from "@/app/dashboard/page";

// ---------------------------------------------------------------------------
// Fixtures.
// ---------------------------------------------------------------------------

function makeRanking(): RankingSummary {
  return {
    todayPoints: 120,
    todayGlobalRank: 4,
    todayFriendRank: 2,
    weeklyPoints: 800,
    weeklyGlobalRank: 7,
    weeklyFriendRank: 3,
    totalPoints: 4200,
    dailyBestRank: 1,
    weeklyBestRank: 2,
    currentStreak: 3,
    friendCount: 5,
    friendRequestCount: 0,
    level: 6,
    levelXp: 350,
    levelXpTarget: 500,
    recentRankingActivity: [],
  };
}

function makeDashboard(): DashboardResponse {
  return {
    welcomeMessage: "Welcome",
    currentLevel: "B1",
    learningGoal: null,
    todayTarget: {},
    modules: [],
    progress: {} as DashboardResponse["progress"],
    nextActivity: { moduleType: "VOCABULARY", title: "Next", href: "/vocabulary" },
    lastActivities: [],
    vocabularyReview: {} as DashboardResponse["vocabularyReview"],
    ranking: makeRanking(),
    wallet: { balance: 250 } as DashboardResponse["wallet"],
    avatarEquipment: [],
  };
}

function makeProfile(): UserProfile {
  return {
    id: "user-1",
    email: "learner@example.com",
    username: "LearnerOne",
    avatarUrl: null,
    roles: ["STUDENT"],
    emailVerified: true,
  };
}

function makeLeaderboard(): LeaderboardResponse {
  return {
    scope: "GLOBAL",
    period: "DAILY",
    periodKey: "2024-01-01",
    entries: Array.from({ length: 6 }, (_, index) => ({
      userId: `user-${index + 1}`,
      displayName: `Player ${index + 1}`,
      avatarUrl: null,
      level: null,
      rankPosition: index + 1,
      points: (6 - index) * 100,
      completedActivities: 0,
      activeDays: 0,
      streak: null,
      currentStudent: false,
    })),
    currentStudent: {
      userId: "current",
      displayName: "LearnerOne",
      avatarUrl: null,
      level: null,
      rankPosition: 12,
      points: 42,
      completedActivities: 0,
      activeDays: 0,
      streak: null,
      currentStudent: true,
    },
  };
}

/** Resolve every data request with healthy "ready" fixtures. */
function mockReadyData() {
  getDashboardMock.mockResolvedValue(makeDashboard());
  getCurrentUserMock.mockResolvedValue(makeProfile());
  getAvatarMock.mockResolvedValue({
    wallet: { balance: 250 },
    ownedItems: [],
    equipment: [],
  });
  getLeaderboardMock.mockResolvedValue(makeLeaderboard());
  getRankingSummaryMock.mockResolvedValue(makeRanking());
}

beforeEach(() => {
  routerPush.mockReset();
  routerReplace.mockReset();
  getDashboardMock.mockReset();
  getCurrentUserMock.mockReset();
  getAvatarMock.mockReset();
  getLeaderboardMock.mockReset();
  getRankingSummaryMock.mockReset();
  getRankingSummaryMock.mockResolvedValue(makeRanking());
  getAvatarMock.mockResolvedValue({
    wallet: { balance: 0 },
    ownedItems: [],
    equipment: [],
  });
  // Reset persisted locale so each test starts at the Vietnamese default.
  window.localStorage.clear();
});

afterEach(() => {
  window.localStorage.clear();
});

describe("Pixel dashboard integration", () => {
  it("renders the three-column dashboard with every panel inside the shared header (Req 1.1, 1.2, 1.3)", async () => {
    mockReadyData();

    const { container } = render(<DashboardPage />);

    // Wait until the data-bound panels reach the ready state (streak content).
    expect(await screen.findByText("STUDY STREAK")).toBeInTheDocument();

    // Three-column dashboard region with left / center / right columns in order.
    const region = screen.getByRole("region", { name: "Dashboard" });
    expect(region).toHaveClass("pixel-dashboard-shell");
    expect(container.querySelector(".pixel-dashboard-shell__col--left")).not.toBeNull();
    expect(container.querySelector(".pixel-dashboard-shell__col--center")).not.toBeNull();
    expect(container.querySelector(".pixel-dashboard-shell__col--right")).not.toBeNull();

    // Every panel title is present (Vietnamese default).
    expect(screen.getByText("PHI PHAI")).toBeInTheDocument(); // Mascot
    expect(screen.getByText("STUDY STREAK")).toBeInTheDocument(); // Streak
    expect(screen.getByText("NHÂN VẬT")).toBeInTheDocument(); // Character
    expect(screen.getByText("PHỐ KỸ NĂNG TIẾNG ANH")).toBeInTheDocument(); // Skill city
    expect(screen.getByText("BẢNG XẾP HẠNG")).toBeInTheDocument(); // Leaderboard

    // Hint bar text.
    expect(
      screen.getByText("Click vào từng tòa nhà để học và nâng cấp kỹ năng tương ứng!"),
    ).toBeInTheDocument();

    // Shared AppShell header is present: brand text + a Logout action.
    expect(screen.getByText("EDIFY")).toBeInTheDocument();
    expect(await screen.findByRole("button", { name: /logout/i })).toBeInTheDocument();
    const avatarLink = screen.getByRole("link", { name: "Edit avatar character" });
    expect(avatarLink).toHaveAttribute("href", "/avatar");
  }, 10000);

  it("re-renders titles/skill labels/weekdays/hint/scope into English and reverts to Vietnamese (Req 12.4, 12.5)", async () => {
    mockReadyData();

    const user = userEvent.setup();
    render(<DashboardPage />);

    // Vietnamese defaults are shown first (streak labels confirm ready state).
    expect(await screen.findByText("T2")).toBeInTheDocument();
    expect(screen.getByText("NGHE")).toBeInTheDocument();
    expect(screen.getByText("PHỐ KỸ NĂNG TIẾNG ANH")).toBeInTheDocument();
    expect(screen.getByText("BẢNG XẾP HẠNG")).toBeInTheDocument();
    expect(screen.getByText("Toàn cầu")).toBeInTheDocument();

    // Switch to English via the toolbar language switcher.
    await user.click(screen.getByText("English"));

    // Skill labels, panel titles, weekday labels, hint, and scope all switch.
    expect(await screen.findByText("ENGLISH SKILL CITY")).toBeInTheDocument();
    expect(screen.getByText("LEADERBOARD")).toBeInTheDocument();
    expect(screen.getByText("LISTENING")).toBeInTheDocument();
    expect(screen.getByText("Mon")).toBeInTheDocument();
    expect(
      screen.getByText("Click each building to study and upgrade the matching skill!"),
    ).toBeInTheDocument();
    expect(screen.getByText("Global")).toBeInTheDocument();

    // Vietnamese-only strings are gone after the switch.
    expect(screen.queryByText("PHỐ KỸ NĂNG TIẾNG ANH")).not.toBeInTheDocument();
    expect(screen.queryByText("NGHE")).not.toBeInTheDocument();
    expect(screen.queryByText("T2")).not.toBeInTheDocument();

    // Revert to Vietnamese.
    await user.click(screen.getByText("Tiếng Việt"));

    expect(await screen.findByText("PHỐ KỸ NĂNG TIẾNG ANH")).toBeInTheDocument();
    expect(screen.getByText("BẢNG XẾP HẠNG")).toBeInTheDocument();
    expect(screen.getByText("NGHE")).toBeInTheDocument();
    expect(screen.getByText("T2")).toBeInTheDocument();
    expect(screen.getByText("Toàn cầu")).toBeInTheDocument();

    // The brand text never changes with the language (Req 12.7).
    expect(screen.getByText("EDIFY")).toBeInTheDocument();
  });

  it("persists the chosen language across a simulated remount (Req 12.6)", async () => {
    mockReadyData();

    const user = userEvent.setup();
    const { unmount } = render(<DashboardPage />);

    // Switch to English, then confirm it took effect.
    await screen.findByText("PHỐ KỸ NĂNG TIẾNG ANH");
    await user.click(screen.getByText("English"));
    expect(await screen.findByText("ENGLISH SKILL CITY")).toBeInTheDocument();

    // The choice is written to persistent storage.
    expect(window.localStorage.getItem("edify.lang")).toBe("en");

    // Unmount + remount (fresh page instance) reads the persisted locale.
    unmount();
    render(<DashboardPage />);

    // English persists without an explicit switch.
    expect(await screen.findByText("ENGLISH SKILL CITY")).toBeInTheDocument();
    expect(screen.getByText("LEADERBOARD")).toBeInTheDocument();
    expect(screen.getByText("LISTENING")).toBeInTheDocument();
  });

  it("preserves the layout while data is loading: every panel frame stays present (Req 10.2)", async () => {
    // Never-resolving promises keep the data-bound panels in the loading state.
    getDashboardMock.mockReturnValue(new Promise(() => {}));
    getCurrentUserMock.mockReturnValue(new Promise(() => {}));
    getLeaderboardMock.mockReturnValue(new Promise(() => {}));
    getRankingSummaryMock.mockReturnValue(new Promise(() => {}));

    const { container } = render(<DashboardPage />);

    // The three-column region and all panel frames render even while loading.
    expect(screen.getByRole("region", { name: "Dashboard" })).toBeInTheDocument();
    expect(container.querySelector(".pixel-dashboard-shell__col--left")).not.toBeNull();
    expect(container.querySelector(".pixel-dashboard-shell__col--center")).not.toBeNull();
    expect(container.querySelector(".pixel-dashboard-shell__col--right")).not.toBeNull();

    // Panel title ribbons are present (frames preserved) regardless of status.
    expect(screen.getByText("STUDY STREAK")).toBeInTheDocument();
    expect(screen.getByText("NHÂN VẬT")).toBeInTheDocument();
    expect(screen.getByText("BẢNG XẾP HẠNG")).toBeInTheDocument();
    expect(screen.getByText("PHỐ KỸ NĂNG TIẾNG ANH")).toBeInTheDocument();
  });

  it("preserves the layout when data requests fail: every panel frame stays present (Req 10.3)", async () => {
    getDashboardMock.mockRejectedValue(new Error("dashboard failed"));
    getCurrentUserMock.mockRejectedValue(new Error("profile failed"));
    getLeaderboardMock.mockRejectedValue(new Error("leaderboard failed"));
    getRankingSummaryMock.mockResolvedValue(makeRanking());

    const { container } = render(<DashboardPage />);

    // Wait for the error states to settle.
    await waitFor(() => {
      expect(screen.getByText("Không tải được bảng xếp hạng.")).toBeInTheDocument();
    });

    // The region and all panel frames remain present in the error state.
    expect(screen.getByRole("region", { name: "Dashboard" })).toBeInTheDocument();
    expect(container.querySelector(".pixel-dashboard-shell__col--left")).not.toBeNull();
    expect(container.querySelector(".pixel-dashboard-shell__col--center")).not.toBeNull();
    expect(container.querySelector(".pixel-dashboard-shell__col--right")).not.toBeNull();

    expect(screen.getByText("STUDY STREAK")).toBeInTheDocument();
    expect(screen.getByText("NHÂN VẬT")).toBeInTheDocument();
    expect(screen.getByText("BẢNG XẾP HẠNG")).toBeInTheDocument();
    expect(screen.getByText("PHỐ KỸ NĂNG TIẾNG ANH")).toBeInTheDocument();

    // Inline error indications are surfaced while frames are preserved.
    expect(screen.getByText("Không tải được chuỗi ngày học.")).toBeInTheDocument();
    expect(screen.getByText("Không tải được thông tin nhân vật.")).toBeInTheDocument();
  });
});
