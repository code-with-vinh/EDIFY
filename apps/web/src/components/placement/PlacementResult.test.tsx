import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

import { PlacementResult } from "./PlacementResult";

const result = {
  overallLevel: "B1" as const,
  skillLevels: [
    { skill: "VOCABULARY" as const, level: "B2" as const, confidence: 0.82, questionCount: 5 },
    { skill: "GRAMMAR" as const, level: "B1" as const, confidence: 0.76, questionCount: 6 },
    { skill: "READING" as const, level: "B1" as const, confidence: 0.8, questionCount: 5 },
    { skill: "LISTENING" as const, level: "A2" as const, confidence: 0.72, questionCount: 6 },
  ],
  confidence: 0.78,
  weakSkills: ["LISTENING" as const],
  recommendedPath: "Balanced B1 route",
  nextGameArea: "B1 Skill District",
  completedAt: "2026-06-10T08:00:00Z",
  retakeEligible: false,
  nextRetakeAt: "2026-06-17T08:00:00Z",
  reviewItems: [
    {
      questionId: "Q1",
      skill: "VOCABULARY" as const,
      level: "B1" as const,
      type: "MULTIPLE_CHOICE" as const,
      question: "Choose the best meaning of resilient.",
      passage: null,
      audioUrl: null,
      audioDurationSec: null,
      transcript: null,
      options: ["fragile", "resilient", "silent", "formal"],
      selectedAnswer: "fragile",
      correctAnswer: "resilient",
      correct: false,
      explanation: "Resilient means able to recover quickly.",
      timeSpentMs: 12000,
    },
  ],
};

describe("PlacementResult", () => {
  it("renders overall and per-skill levels with the unlocked game area", () => {
    render(<PlacementResult result={result} onDashboard={vi.fn()} onRetake={vi.fn()} />);

    expect(screen.getByRole("heading", { name: "B1 Skill District unlocked" })).toBeInTheDocument();
    expect(screen.getByText("Balanced B1 route")).toBeInTheDocument();
    expect(screen.getAllByText("LISTENING")).toHaveLength(2);
    expect(screen.getByText("A2")).toBeInTheDocument();
  });

  it("opens the skill city and keeps retake disabled during cooldown", async () => {
    const user = userEvent.setup();
    const onDashboard = vi.fn();
    render(<PlacementResult result={result} onDashboard={onDashboard} onRetake={vi.fn()} />);

    await user.click(screen.getByRole("button", { name: /enter skill city/i }));
    expect(onDashboard).toHaveBeenCalledOnce();
    expect(screen.getByRole("button", { name: /retake after/i })).toBeDisabled();
  });

  it("shows answer review only after the learner asks to view answers", async () => {
    const user = userEvent.setup();
    render(<PlacementResult result={result} onDashboard={vi.fn()} onRetake={vi.fn()} />);

    expect(screen.queryByText("Choose the best meaning of resilient.")).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /view answers/i }));
    await user.click(screen.getByText("Question 1"));

    expect(screen.getByText("Choose the best meaning of resilient.")).toBeInTheDocument();
    expect(screen.getByText("Correct answer")).toBeInTheDocument();
    expect(screen.getByText("Your answer")).toBeInTheDocument();
    expect(screen.getByText("Resilient means able to recover quickly.")).toBeInTheDocument();
  });
});
