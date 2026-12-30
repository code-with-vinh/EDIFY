"use client";

import { Button, Card, Radio, Result, Space, Tag, Typography } from "antd";
import { CheckCircle2, Send, XCircle } from "lucide-react";

import type { AttemptFeedback, AttemptResponse, Question } from "@/lib/practice-api";

export type SelectedAnswers = Record<number, number>;

export function QuestionSet({
  questions,
  selectedAnswers,
  submitting,
  result,
  onSelect,
  onSubmit,
}: {
  questions: Question[];
  selectedAnswers: SelectedAnswers;
  submitting?: boolean;
  result?: AttemptResponse | null;
  onSelect: (questionId: number, answerOptionId: number) => void;
  onSubmit: () => void;
}) {
  const allAnswered = questions.length > 0 && questions.every((question) => selectedAnswers[question.id]);
  const feedbackByQuestion = new Map((result?.feedback ?? []).map((item) => [item.questionId, item]));

  return (
    <Space orientation="vertical" size={16} style={{ width: "100%" }}>
      {questions.map((question, index) => {
        const feedback = feedbackByQuestion.get(question.id);

        return (
          <Card key={question.id}>
            <Space orientation="vertical" size={12} style={{ width: "100%" }}>
              <Typography.Text strong>
                {index + 1}. {question.prompt}
              </Typography.Text>

              <Radio.Group
                className="edify-practice-options-group"
                value={selectedAnswers[question.id]}
                disabled={Boolean(result)}
                onChange={(event) => onSelect(question.id, event.target.value as number)}
                style={{ width: "100%" }}
              >
                <Space orientation="vertical" style={{ width: "100%" }}>
                  {question.options.map((option) => (
                    <Radio key={option.id} value={option.id}>
                      <span className="edify-practice-option">
                        <Tag>{option.label}</Tag>
                        <span className="edify-practice-option__text">{option.text}</span>
                        {renderOptionFeedback(option.id, feedback)}
                      </span>
                    </Radio>
                  ))}
                </Space>
              </Radio.Group>

              {feedback && question.explanation ? (
                <Typography.Text type="secondary">{question.explanation}</Typography.Text>
              ) : null}
            </Space>
          </Card>
        );
      })}

      {result ? (
        <Result
          status={result.correctAnswers === result.totalQuestions ? "success" : "info"}
          title={`${result.scorePercent}%`}
          subTitle={`${result.correctAnswers} of ${result.totalQuestions} answers correct`}
        />
      ) : (
        <Button
          type="primary"
          icon={<Send size={16} />}
          disabled={!allAnswered}
          loading={submitting}
          onClick={onSubmit}
        >
          Submit answers
        </Button>
      )}
    </Space>
  );
}

function renderOptionFeedback(optionId: number, feedback?: AttemptFeedback) {
  if (!feedback) {
    return null;
  }

  if (optionId === feedback.correctOptionId) {
    return (
      <Tag color="green" icon={<CheckCircle2 size={12} />}>
        Correct
      </Tag>
    );
  }

  if (optionId === feedback.selectedOptionId && !feedback.correct) {
    return (
      <Tag color="red" icon={<XCircle size={12} />}>
        Your answer
      </Tag>
    );
  }

  return null;
}
