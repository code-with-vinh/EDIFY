import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { PlacementMission } from "./PlacementMission";

const mocks = vi.hoisted(() => ({
  replace: vi.fn(),
  push: vi.fn(),
  startPlacement: vi.fn(),
  answerPlacement: vi.fn(),
  router: null as null | { replace: ReturnType<typeof vi.fn>; push: ReturnType<typeof vi.fn> },
}));

mocks.router = { replace: mocks.replace, push: mocks.push };

vi.mock("next/navigation", () => ({
  useRouter: () => mocks.router,
}));

vi.mock("@/lib/placement-api", async () => {
  const actual = await vi.importActual<typeof import("@/lib/placement-api")>("@/lib/placement-api");
  return { ...actual, startPlacement: mocks.startPlacement, answerPlacement: mocks.answerPlacement };
});

const session = {
  sessionId: "session-1",
  status: "IN_PROGRESS" as const,
  nextQuestion: {
    id: "VOC-A2-01",
    skill: "VOCABULARY" as const,
    level: "A2" as const,
    type: "MULTIPLE_CHOICE" as const,
    question: "Which word means a place to live?",
    passage: null,
    audioUrl: null,
    audioDurationSec: null,
    options: ["house", "quickly"],
    estimatedTimeSec: 10,
  },
  progress: {
    currentSkill: "VOCABULARY" as const,
    completedSkills: [],
    answeredQuestions: 0,
    maximumQuestions: 28,
    estimatedLevelSoFar: "A2" as const,
  },
  result: null,
};

const nextQuestion = {
  ...session.nextQuestion,
  id: "VOC-A2-02",
  question: "Which option means a drink?",
  options: ["water", "house"],
};

describe("PlacementMission", () => {
  beforeEach(() => {
    window.localStorage.setItem("edify.auth.token", "token");
    mocks.startPlacement.mockResolvedValue(session);
    mocks.answerPlacement.mockReset();
    mocks.replace.mockReset();
    mocks.push.mockReset();
  });

  it("shows an unscored tutorial before exposing the first adaptive question", async () => {
    const user = userEvent.setup();
    render(<PlacementMission />);

    expect(await screen.findByRole("heading", { name: "Word Vault gate" })).toBeInTheDocument();
    expect(screen.getByText("C1")).toBeInTheDocument();
    expect(screen.getByText("C2")).toBeInTheDocument();
    expect(screen.queryByText(session.nextQuestion.question)).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /start this challenge/i }));
    expect(screen.getByText(session.nextQuestion.question)).toBeInTheDocument();
    expect(screen.getByText("Word Vault")).toBeInTheDocument();
    expect(screen.getByText("C1")).toBeInTheDocument();
    expect(screen.getByText("C2")).toBeInTheDocument();
  });

  it("submits the selected answer silently and advances to the next question", async () => {
    const user = userEvent.setup();
    mocks.answerPlacement.mockResolvedValue({
      correct: true,
      explanation: "House is correct.",
      transcript: null,
      session: {
        ...session,
        nextQuestion,
        progress: { ...session.progress, answeredQuestions: 1 },
      },
    });
    render(<PlacementMission />);

    await user.click(await screen.findByRole("button", { name: /start this challenge/i }));
    fireEvent.click(screen.getByRole("radio", { name: "A house" }));
    await user.click(screen.getByRole("button", { name: /lock answer/i }));

    await waitFor(() => expect(mocks.answerPlacement).toHaveBeenCalled());
    expect(await screen.findByText(nextQuestion.question)).toBeInTheDocument();
    expect(screen.queryByText("House is correct.")).not.toBeInTheDocument();
    expect(screen.queryByText(/correct/i)).not.toBeInTheDocument();
    expect(screen.queryByText(/transcript/i)).not.toBeInTheDocument();
  });
});
