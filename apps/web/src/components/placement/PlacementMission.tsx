"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { Button, Card, Progress, Space, Typography, message } from "antd";
import { Compass, Gamepad2 } from "lucide-react";

import { MascotCoach } from "@/components/mascot/MascotCoach";
import { getStoredToken } from "@/lib/auth";
import {
  answerPlacement,
  startPlacement,
  type PlacementSession,
  type PlacementSkill,
} from "@/lib/placement-api";

import { PlacementQuestionCard } from "./PlacementQuestionCard";

const tutorials: Record<PlacementSkill, string> = {
  VOCABULARY: "Word Vault opens first. Pick meanings like keys; the system watches how far up the A1-C2 tower you can climb.",
  GRAMMAR: "Grammar Circuit is about pattern repair. Read the whole sentence, then choose the most natural form.",
  READING: "Clue Hunt gives you a short passage. The right answer must be proven by the text, not guessed.",
  LISTENING: "Echo Radar uses audio signals. Play the sound before answering; the transcript stays hidden during the challenge.",
};

const gateNames: Record<PlacementSkill, string> = {
  VOCABULARY: "Word Vault",
  GRAMMAR: "Grammar Circuit",
  READING: "Clue Hunt",
  LISTENING: "Echo Radar",
};

export function PlacementMission() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const messageApiRef = useRef(messageApi);
  const [session, setSession] = useState<PlacementSession | null>(null);
  const [selected, setSelected] = useState<string | null>(null);
  const [tutorialSkill, setTutorialSkill] = useState<PlacementSkill | null>(null);
  const [seenSkills, setSeenSkills] = useState<PlacementSkill[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const startedAt = useRef(0);

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    startPlacement(token)
      .then((next) => {
        if (next.status === "COMPLETED") {
          router.replace("/onboarding/placement/result");
          return;
        }
        setSession(next);
        const skill = next.nextQuestion?.skill;
        if (skill) setTutorialSkill(skill);
        startedAt.current = Date.now();
      })
      .catch(() => messageApiRef.current.error("Could not start the placement mission."))
      .finally(() => setLoading(false));
  }, [router]);

  async function submit() {
    const token = getStoredToken();
    const question = session?.nextQuestion;
    if (!token || !session || !question || !selected) return;

    setSubmitting(true);
    try {
      const response = await answerPlacement(
        token,
        session.sessionId,
        question.id,
        selected,
        Math.max(0, Date.now() - startedAt.current),
      );
      setSelected(null);
      setSession(response.session);
      if (response.session.status === "COMPLETED") {
        router.push("/onboarding/placement/result");
        return;
      }
      const nextSkill = response.session.nextQuestion?.skill;
      if (nextSkill && !seenSkills.includes(nextSkill)) setTutorialSkill(nextSkill);
      startedAt.current = Date.now();
    } catch {
      messageApi.error("Your answer could not be saved. Please try again.");
    } finally {
      setSubmitting(false);
    }
  }

  if (loading || !session) {
    return <Card loading style={{ minHeight: 360 }} />;
  }

  const question = session.nextQuestion;
  if (!question) return null;
  const percent = Math.round((session.progress.answeredQuestions / session.progress.maximumQuestions) * 100);

  if (tutorialSkill) {
    return (
      <Card className="placement-intro-card">
        {contextHolder}
        <Gamepad2 size={42} />
        <Typography.Title level={2}>{gateNames[tutorialSkill]} gate</Typography.Title>
        <Typography.Paragraph>{tutorials[tutorialSkill]}</Typography.Paragraph>
        <div className="placement-gate-preview">
          <span>A1</span>
          <span>A2</span>
          <span>B1</span>
          <span>B2</span>
          <span>C1</span>
          <span>C2</span>
        </div>
        <Button
          type="primary"
          size="large"
          icon={<Compass size={18} />}
          onClick={() => {
            setSeenSkills((current) => current.includes(tutorialSkill) ? current : [...current, tutorialSkill]);
            setTutorialSkill(null);
            startedAt.current = Date.now();
          }}
        >
          Start this challenge
        </Button>
      </Card>
    );
  }

  return (
    <Space orientation="vertical" size={16} style={{ width: "100%" }}>
      {contextHolder}
      <div className="placement-progress-row">
        <div>
          <Typography.Text strong>Finding your best game area</Typography.Text>
          <Typography.Text type="secondary" style={{ display: "block" }}>
            {session.progress.answeredQuestions} answered · {session.progress.completedSkills.length}/4 gates cleared
          </Typography.Text>
        </div>
        <Progress type="circle" size={58} percent={Math.min(100, percent)} />
      </div>

      <MascotCoach
        variant="compact"
        message="No instant result reveal here. I quietly calibrate the next checkpoint from your route."
      />

      <PlacementQuestionCard
        question={question}
        selected={selected}
        submitting={submitting}
        onSelect={setSelected}
        onSubmit={() => void submit()}
      />
    </Space>
  );
}
