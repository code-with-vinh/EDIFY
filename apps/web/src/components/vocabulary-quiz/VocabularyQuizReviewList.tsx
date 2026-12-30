"use client";

import { Card, Space, Tag, Typography } from "antd";
import { CheckCircle2, XCircle } from "lucide-react";

import type { VocabularyQuizReviewItem } from "@/lib/vocabulary-quiz-api";

function isReviewItemCorrect(item: VocabularyQuizReviewItem) {
  return item.correct ?? item.isCorrect ?? false;
}

export function VocabularyQuizReviewList({
  items,
  correctCount: resultCorrectCount,
}: {
  items: VocabularyQuizReviewItem[];
  correctCount?: number;
}) {
  const correctCount = resultCorrectCount ?? items.filter(isReviewItemCorrect).length;

  return (
    <Card
      title={
        <Space wrap size={8}>
          <span>Question review</span>
          <Tag color="green">
            {correctCount}/{items.length} correct
          </Tag>
        </Space>
      }
    >
      <Space orientation="vertical" size={14} style={{ width: "100%" }}>
        {items.map((item, index) => {
          const itemCorrect = isReviewItemCorrect(item);

          return (
            <div
              className={`edify-quiz-review-card ${itemCorrect ? "is-correct" : "is-wrong"}`}
              key={item.questionId}
            >
              <div className="edify-quiz-review-card-header">
                <Space align="start" size={10}>
                  <span className="edify-quiz-review-index">{index + 1}</span>
                  <div>
                    <Typography.Text className="edify-quiz-review-question" strong>
                      {item.questionText}
                    </Typography.Text>
                    <div className="text-xs text-[#5f574c]">Question {index + 1} of {items.length}</div>
                  </div>
                </Space>
                <div className="edify-quiz-review-status-wrap">
                  <Tag
                    className="edify-quiz-review-status"
                    color={itemCorrect ? "green" : "red"}
                    icon={itemCorrect ? <CheckCircle2 size={14} /> : <XCircle size={14} />}
                  >
                    {itemCorrect ? "Correct answer" : "Wrong answer"}
                  </Tag>
                  <Typography.Text className="edify-quiz-review-status-note" type="secondary">
                    {itemCorrect ? "Counted in your score." : "Added to retry and wrong-word review."}
                  </Typography.Text>
                </div>
              </div>

              <div className="edify-quiz-review-answers">
                <div className={`edify-quiz-answer-box ${itemCorrect ? "is-correct" : "is-wrong"}`}>
                  <span>Your answer</span>
                  <strong>{item.selectedAnswer || "No answer selected"}</strong>
                </div>
                <div className="edify-quiz-answer-box is-correct">
                  <span>Correct answer</span>
                  <strong>{item.correctAnswer}</strong>
                </div>
              </div>

              {(item.exampleSentence || item.explanation) ? (
                <div className="edify-quiz-review-notes">
                  {item.exampleSentence ? (
                    <Typography.Paragraph className="mb-0">
                      <strong>Example:</strong> {item.exampleSentence}
                    </Typography.Paragraph>
                  ) : null}
                  {item.explanation ? (
                    <Typography.Paragraph className="mb-0" type="secondary">
                      <strong>Meaning:</strong> {item.explanation}
                    </Typography.Paragraph>
                  ) : null}
                </div>
              ) : null}
            </div>
          );
        })}
      </Space>
    </Card>
  );
}
