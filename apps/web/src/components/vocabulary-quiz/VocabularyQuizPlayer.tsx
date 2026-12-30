"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import { Button, Card, Space, Tag, Typography } from "antd";
import { CheckCircle2 } from "lucide-react";

import { MascotCoach } from "@/components/mascot/MascotCoach";
import type { VocabularyQuizQuestion, VocabularyQuizSession } from "@/lib/vocabulary-quiz-api";
import { VocabularyQuizProgress } from "./VocabularyQuizProgress";

const typeLabel: Record<string, string> = {
  WORD_TO_MEANING: "Choose the meaning",
  MEANING_TO_WORD: "Choose the word",
};

export function VocabularyQuizPlayer({
  session,
  saving,
  submitting,
  onAnswer,
  onSubmit,
}: {
  session: VocabularyQuizSession;
  saving: boolean;
  submitting: boolean;
  onAnswer: (question: VocabularyQuizQuestion, optionId: string) => void;
  onSubmit: () => void;
}) {
  const questions = useMemo(
    () => [...session.questions].sort((left, right) => left.orderIndex - right.orderIndex),
    [session.questions],
  );
  const answered = questions.filter((candidate) => candidate.selectedOptionId).length;
  const total = questions.length;
  const complete = answered === total;
  const [activeQuestionId, setActiveQuestionId] = useState<number | null>(
    questions[0]?.id ?? null,
  );
  const [latestAnsweredQuestionId, setLatestAnsweredQuestionId] = useState<number | null>(null);
  const questionRefs = useRef<Map<number, HTMLDivElement | null>>(new Map());
  const latestAnsweredQuestion = questions.find((question) => question.id === latestAnsweredQuestionId);
  const latestCoach =
    latestAnsweredQuestion?.isCorrect === true
      ? {
          title: "Correct",
          message: "Sharp answer. You picked the meaning cleanly.",
          tone: "success" as const,
        }
      : latestAnsweredQuestion?.isCorrect === false
        ? {
            title: "Review this one",
            message: "Close enough to learn from. Check the right answer after you submit.",
            tone: "review" as const,
          }
        : latestAnsweredQuestion?.selectedOptionId
          ? {
              title: "Answer saved",
              message: "Good. Keep moving through the set and submit when every question is done.",
              tone: "coach" as const,
            }
          : null;

  useEffect(() => {
    if (typeof window === "undefined" || !("IntersectionObserver" in window)) {
      return;
    }
    const observer = new IntersectionObserver(
      (entries) => {
        const visible = entries
          .filter((entry) => entry.isIntersecting)
          .sort((left, right) => right.intersectionRatio - left.intersectionRatio);
        if (visible[0]) {
          const id = Number((visible[0].target as HTMLElement).dataset.questionId);
          if (Number.isFinite(id)) {
            setActiveQuestionId(id);
          }
        }
      },
      { rootMargin: "-30% 0px -55% 0px", threshold: [0, 0.25, 0.5, 0.75, 1] },
    );
    questionRefs.current.forEach((node) => {
      if (node) {
        observer.observe(node);
      }
    });
    return () => observer.disconnect();
  }, [questions]);

  function scrollToQuestion(questionId: number) {
    const node = questionRefs.current.get(questionId);
    if (!node) {
      return;
    }
    setActiveQuestionId(questionId);
    node.scrollIntoView({ behavior: "smooth", block: "start" });
  }

  if (!total) {
    return (
      <MascotCoach
        message="No quiz questions are ready for this session yet. Start a new quiz and I will help you practice."
        title="No questions"
        tone="empty"
        variant="empty"
      />
    );
  }

  return (
    <div className="edify-quiz-runner">
      <aside className="edify-quiz-sidebar">
        <Card className="edify-quiz-sidebar-card">
          <Space orientation="vertical" size={12} style={{ width: "100%" }}>
            <VocabularyQuizProgress current={answered + 1 > total ? total : answered + 1} total={total} answered={answered} />
            <div className="edify-quiz-sidebar-list" role="list">
              {questions.map((question, index) => {
                const isAnswered = Boolean(question.selectedOptionId);
                const isActive = activeQuestionId === question.id;
                const stateClass = isActive
                  ? "is-active"
                  : isAnswered
                    ? "is-answered"
                    : "";
                return (
                  <button
                    key={question.id}
                    type="button"
                    role="listitem"
                    className={`edify-quiz-sidebar-item ${stateClass}`.trim()}
                    onClick={() => scrollToQuestion(question.id)}
                    aria-current={isActive ? "true" : undefined}
                  >
                    <span className="edify-quiz-sidebar-index">{index + 1}</span>
                    <span className="edify-quiz-sidebar-text">{question.questionText}</span>
                    {isAnswered ? (
                      <CheckCircle2 size={16} className="edify-quiz-sidebar-check" aria-hidden />
                    ) : null}
                  </button>
                );
              })}
            </div>
          </Space>
        </Card>
      </aside>

      <div className="edify-quiz-stream">
        <Space orientation="vertical" size={20} style={{ width: "100%" }}>
          {questions.map((question, index) => (
            <div
              key={question.id}
              ref={(node) => {
                if (node) {
                  questionRefs.current.set(question.id, node);
                } else {
                  questionRefs.current.delete(question.id);
                }
              }}
              data-question-id={question.id}
              className={`edify-quiz-question-anchor${activeQuestionId === question.id ? " is-active" : ""}`}
            >
              <Card className="edify-quiz-question-card">
                <Space orientation="vertical" size={16} style={{ width: "100%" }}>
                  <Space wrap>
                    <Tag color="blue">Question {index + 1}</Tag>
                    <Tag>{typeLabel[question.questionType] ?? question.questionType}</Tag>
                  </Space>
                  <Typography.Title level={2} className="edify-quiz-question-text">
                    {question.questionText}
                  </Typography.Title>
                  <Space className="edify-quiz-option-group" orientation="vertical" size={10}>
                    {question.options.map((option) => {
                      const selected = question.selectedOptionId === option.id;
                      return (
                        <Button
                          block
                          className={selected ? "edify-quiz-option edify-quiz-option-selected" : "edify-quiz-option"}
                          disabled={saving}
                          key={option.id}
                          type={selected ? "primary" : "default"}
                          onClick={() => {
                            setLatestAnsweredQuestionId(question.id);
                            onAnswer(question, option.id);
                          }}
                        >
                          <Typography.Text>{option.text}</Typography.Text>
                        </Button>
                      );
                    })}
                  </Space>
                  {latestCoach && latestAnsweredQuestionId === question.id ? (
                    <MascotCoach
                      className="edify-quiz-mascot"
                      imageSize={58}
                      message={latestCoach.message}
                      title={latestCoach.title}
                      tone={latestCoach.tone}
                      variant="bubble"
                    />
                  ) : null}
                </Space>
              </Card>
            </div>
          ))}

          <Card className="edify-quiz-submit-card">
            <Space wrap style={{ justifyContent: "space-between", width: "100%" }} size={12}>
              <Typography.Text type="secondary">
                {answered}/{total} answered
              </Typography.Text>
              <Button
                type="primary"
                icon={<CheckCircle2 size={16} />}
                disabled={!complete}
                loading={submitting}
                onClick={onSubmit}
              >
                Submit quiz
              </Button>
            </Space>
          </Card>
        </Space>
      </div>
    </div>
  );
}
