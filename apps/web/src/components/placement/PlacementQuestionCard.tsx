"use client";

import { Button, Card, Radio, Space, Tag, Typography } from "antd";
import { BookOpenCheck, CircuitBoard, Headphones, KeyRound, Radar, Send, Trophy } from "lucide-react";

import type { PlacementQuestion } from "@/lib/placement-api";

const levelTrack = ["A1", "A2", "B1", "B2", "C1", "C2"] as const;

const missionThemes = {
  VOCABULARY: {
    title: "Word Vault",
    objective: "Pick the key that unlocks the meaning.",
    color: "green",
    Icon: KeyRound,
  },
  GRAMMAR: {
    title: "Grammar Circuit",
    objective: "Repair the sentence circuit with the cleanest pattern.",
    color: "purple",
    Icon: CircuitBoard,
  },
  READING: {
    title: "Clue Hunt",
    objective: "Use the passage as your map. Choose only what the text supports.",
    color: "blue",
    Icon: BookOpenCheck,
  },
  LISTENING: {
    title: "Echo Radar",
    objective: "Tune into the audio signal, then lock the matching answer.",
    color: "orange",
    Icon: Radar,
  },
} as const;

export function PlacementQuestionCard({
  question,
  selected,
  submitting,
  onSelect,
  onSubmit,
}: {
  question: PlacementQuestion;
  selected: string | null;
  submitting: boolean;
  onSelect: (answer: string) => void;
  onSubmit: () => void;
}) {
  const mission = missionThemes[question.skill];
  const MissionIcon = mission.Icon;

  return (
    <Card className="placement-question-card">
      <div className="placement-mission-brief">
        <div className="placement-mission-icon">
          <MissionIcon size={24} />
        </div>
        <div>
          <Space wrap style={{ marginBottom: 6 }}>
            <Tag color={mission.color}>{mission.title}</Tag>
            <Tag>{question.skill}</Tag>
            <Tag icon={<Trophy size={12} />}>{question.level} checkpoint</Tag>
          </Space>
          <Typography.Title level={3} style={{ margin: 0 }}>
            {mission.objective}
          </Typography.Title>
        </div>
      </div>

      <div className="placement-level-track" aria-label={`Current checkpoint ${question.level}`}>
        {levelTrack.map((level) => (
          <span
            key={level}
            className={`placement-level-node${level === question.level ? " is-current" : ""}`}
          >
            {level}
          </span>
        ))}
      </div>

      {question.passage ? (
        <Card size="small" className="placement-passage">
          <Typography.Paragraph style={{ margin: 0 }}>{question.passage}</Typography.Paragraph>
        </Card>
      ) : null}

      {question.audioUrl ? (
        <div className="placement-audio">
          <Space align="center">
            <Headphones size={20} />
            <Typography.Text strong>Listen before choosing</Typography.Text>
          </Space>
          <audio controls preload="metadata" src={question.audioUrl} style={{ width: "100%" }} />
        </div>
      ) : null}

      <Typography.Title level={3}>{question.question}</Typography.Title>
      <Radio.Group value={selected} onChange={(event) => onSelect(event.target.value)} style={{ width: "100%" }}>
        <Space orientation="vertical" size={10} style={{ width: "100%" }}>
          {question.options.map((option, index) => (
            <Radio.Button key={option} value={option} className="placement-option">
              <span className="placement-option-key">{String.fromCharCode(65 + index)}</span>
              {option}
            </Radio.Button>
          ))}
        </Space>
      </Radio.Group>

      <Button
        type="primary"
        size="large"
        icon={<Send size={17} />}
        disabled={!selected}
        loading={submitting}
        onClick={onSubmit}
        style={{ marginTop: 20 }}
      >
        Lock answer
      </Button>
    </Card>
  );
}
