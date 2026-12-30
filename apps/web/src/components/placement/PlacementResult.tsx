"use client";

import { useState } from "react";

import { Button, Card, Col, Collapse, Progress, Row, Space, Tag, Typography } from "antd";
import { ArrowRight, CheckCircle2, Eye, EyeOff, RotateCcw, Trophy, XCircle } from "lucide-react";

import type { PlacementResult as PlacementResultData } from "@/lib/placement-api";

export function PlacementResult({
  result,
  retaking = false,
  onDashboard,
  onRetake,
}: {
  result: PlacementResultData;
  retaking?: boolean;
  onDashboard: () => void;
  onRetake: () => void;
}) {
  const [showAnswers, setShowAnswers] = useState(false);
  const reviewItems = result.reviewItems ?? [];

  return (
    <Space orientation="vertical" size={20} style={{ width: "100%" }}>
      <Card className="placement-result-hero">
        <Trophy size={44} />
        <Typography.Title level={1}>{result.nextGameArea} unlocked</Typography.Title>
        <Typography.Paragraph>
          Your current overall level is <strong>{result.overallLevel}</strong>. The route below uses each skill result separately.
        </Typography.Paragraph>
        <Space wrap>
          <Tag color="gold">{result.recommendedPath}</Tag>
          <Tag color="blue">Confidence {Math.round(result.confidence * 100)}%</Tag>
        </Space>
      </Card>

      <Row gutter={[16, 16]}>
        {result.skillLevels.map((skill) => (
          <Col xs={24} sm={12} key={skill.skill}>
            <Card>
              <Space style={{ justifyContent: "space-between", width: "100%" }}>
                <div>
                  <Typography.Text type="secondary">{skill.skill}</Typography.Text>
                  <Typography.Title level={2} style={{ margin: 0 }}>{skill.level}</Typography.Title>
                </div>
                <Progress type="circle" size={60} percent={Math.round(skill.confidence * 100)} />
              </Space>
            </Card>
          </Col>
        ))}
      </Row>

      {result.weakSkills.length ? (
        <Card>
          <Typography.Title level={4}>Skills to strengthen first</Typography.Title>
          <Space wrap>{result.weakSkills.map((skill) => <Tag key={skill} color="orange">{skill}</Tag>)}</Space>
        </Card>
      ) : null}

      <Space wrap>
        <Button type="primary" size="large" icon={<ArrowRight size={18} />} onClick={onDashboard}>
          Enter skill city
        </Button>
        <Button
          size="large"
          icon={showAnswers ? <EyeOff size={18} /> : <Eye size={18} />}
          disabled={reviewItems.length === 0}
          onClick={() => setShowAnswers((current) => !current)}
        >
          {showAnswers ? "Hide answers" : "View answers"}
        </Button>
        <Button
          size="large"
          icon={<RotateCcw size={18} />}
          disabled={!result.retakeEligible}
          loading={retaking}
          onClick={onRetake}
        >
          {result.retakeEligible
            ? "Retake placement"
            : `Retake after ${new Date(result.nextRetakeAt).toLocaleDateString()}`}
        </Button>
      </Space>

      {showAnswers && reviewItems.length > 0 ? (
        <Card className="placement-answer-review">
          <Typography.Title level={4}>Answer review</Typography.Title>
          <Collapse
            accordion
            items={reviewItems.map((item, index) => ({
              key: item.questionId,
              label: (
                <Space className="placement-answer-review__label" size={10}>
                  {item.correct ? (
                    <CheckCircle2 size={18} className="placement-answer-review__correct-icon" />
                  ) : (
                    <XCircle size={18} className="placement-answer-review__wrong-icon" />
                  )}
                  <span>{`Question ${index + 1}`}</span>
                  <Tag color={item.correct ? "green" : "red"}>{item.correct ? "Correct" : "Review"}</Tag>
                  <Tag>{item.skill}</Tag>
                  <Tag>{item.level}</Tag>
                </Space>
              ),
              children: <PlacementAnswerReviewItem item={item} />,
            }))}
          />
        </Card>
      ) : null}
    </Space>
  );
}

function PlacementAnswerReviewItem({ item }: { item: PlacementResultData["reviewItems"][number] }) {
  return (
    <Space orientation="vertical" size={12} style={{ width: "100%" }}>
      {item.passage ? (
        <Card size="small" className="placement-review-passage">
          <Typography.Paragraph style={{ margin: 0 }}>{item.passage}</Typography.Paragraph>
        </Card>
      ) : null}

      {item.audioUrl ? (
        <audio controls src={item.audioUrl} className="placement-review-audio">
          <track kind="captions" />
        </audio>
      ) : null}

      <Typography.Text strong>{item.question}</Typography.Text>

      <div className="placement-review-options">
        {item.options.map((option) => {
          const isSelected = option === item.selectedAnswer;
          const isCorrect = option === item.correctAnswer;
          return (
            <div
              key={option}
              className={[
                "placement-review-option",
                isCorrect ? "is-correct" : "",
                isSelected && !isCorrect ? "is-selected-wrong" : "",
                isSelected ? "is-selected" : "",
              ].filter(Boolean).join(" ")}
            >
              <span>{option}</span>
              <span>
                {isCorrect ? "Correct answer" : isSelected ? "Your answer" : ""}
              </span>
            </div>
          );
        })}
      </div>

      <Card size="small" className="placement-review-explanation">
        <Typography.Text strong>Explanation</Typography.Text>
        <Typography.Paragraph style={{ margin: "6px 0 0" }}>{item.explanation}</Typography.Paragraph>
        {item.transcript ? (
          <>
            <Typography.Text strong>Transcript</Typography.Text>
            <Typography.Paragraph style={{ margin: "6px 0 0" }}>{item.transcript}</Typography.Paragraph>
          </>
        ) : null}
      </Card>
    </Space>
  );
}
