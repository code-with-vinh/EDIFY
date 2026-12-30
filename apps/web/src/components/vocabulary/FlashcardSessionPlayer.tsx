"use client";

import { type CSSProperties, useEffect, useMemo, useRef, useState } from "react";
import { Button, Card, Progress, Space, Tag, Typography } from "antd";
import { CheckCircle2, XCircle } from "lucide-react";

import { MascotCoach } from "@/components/mascot/MascotCoach";
import { normalizeFlashcardResponse, type NewFlashcardResponse, type VocabularySession } from "@/lib/vocabulary-api";

const responseLabels: Record<NewFlashcardResponse, string> = {
  KNOWN: "I know this word",
  UNKNOWN: "I don't know this word",
};

type SlideDirection = "known" | "unknown";
const slideDurationMs = 180;

export function FlashcardSessionPlayer({
  session,
  responding,
  onFlip,
  onRespond,
  onComplete,
}: {
  session: VocabularySession;
  responding: boolean;
  onFlip: (itemId: number) => void;
  onRespond: (itemId: number, response: NewFlashcardResponse) => Promise<boolean>;
  onComplete: () => void;
}) {
  const [index, setIndex] = useState(0);
  const slideTimeoutRef = useRef<number | null>(null);
  const settleTimeoutRef = useRef<number | null>(null);
  const coachTimeoutRef = useRef<number | null>(null);
  const [faceOverrides, setFaceOverrides] = useState<Record<number, boolean>>({});
  const [isSlidingOut, setIsSlidingOut] = useState(false);
  const [slideDirection, setSlideDirection] = useState<SlideDirection | null>(null);
  const [coachMessage, setCoachMessage] = useState<{
    message: string;
    title: string;
    tone: "success" | "review";
  } | null>(null);
  const sortedItems = useMemo(
    () => [...session.items].sort((left, right) => left.itemOrder - right.itemOrder),
    [session.items],
  );
  const item = sortedItems[index];
  const answered = sortedItems.filter((candidate) => candidate.response).length;
  const complete = answered === sortedItems.length;
  const normalizedResponse = normalizeFlashcardResponse(item?.response ?? null);

  useEffect(() => {
    return () => {
      if (slideTimeoutRef.current) {
        window.clearTimeout(slideTimeoutRef.current);
      }
      if (settleTimeoutRef.current) {
        window.clearTimeout(settleTimeoutRef.current);
      }
      if (coachTimeoutRef.current) {
        window.clearTimeout(coachTimeoutRef.current);
      }
    };
  }, []);

  if (!item) {
    return (
      <MascotCoach
        message="No flashcards in this session yet. Choose a source and I will bring a short deck for you."
        title="No flashcards"
        tone="empty"
        variant="empty"
      />
    );
  }

  const cardFlipped = faceOverrides[item.id] ?? item.flipped;

  const animateToNext = (direction: SlideDirection) => {
    if (isSlidingOut) {
      return;
    }

    if (slideTimeoutRef.current) {
      window.clearTimeout(slideTimeoutRef.current);
    }
    if (settleTimeoutRef.current) {
      window.clearTimeout(settleTimeoutRef.current);
    }

    setSlideDirection(direction);
    setIsSlidingOut(true);

    slideTimeoutRef.current = window.setTimeout(() => {
      setIndex((current) => Math.min(sortedItems.length - 1, current + 1));
      setIsSlidingOut(false);
      settleTimeoutRef.current = window.setTimeout(() => setSlideDirection(null), 220);
    }, slideDurationMs);
  };

  const toggleCurrentCard = () => {
    const nextFlipped = !cardFlipped;
    setFaceOverrides((current) => ({ ...current, [item.id]: nextFlipped }));

    if (nextFlipped && !item.flipped) {
      onFlip(item.id);
    }
  };

  const submitResponse = async (response: NewFlashcardResponse) => {
    const saved = await onRespond(item.id, response);
    if (saved) {
      if (coachTimeoutRef.current) {
        window.clearTimeout(coachTimeoutRef.current);
      }

      setCoachMessage(
        response === "KNOWN"
          ? {
              title: "Great memory",
              message: "Nice. This word is already sticking, so keep your rhythm going.",
              tone: "success",
            }
          : {
              title: "Review queued",
              message: "No stress. I will help bring this word back so it becomes easier next time.",
              tone: "review",
            },
      );
      coachTimeoutRef.current = window.setTimeout(() => setCoachMessage(null), 3200);
    }
    if (saved && index < sortedItems.length - 1) {
      animateToNext(response === "KNOWN" ? "known" : "unknown");
    }
  };

  const cardAnimationClass = [
    isSlidingOut && slideDirection ? `is-response-${slideDirection}` : "",
  ]
    .filter(Boolean)
    .join(" ");

  return (
    <Space orientation="vertical" size={16} style={{ width: "100%" }}>
      <Progress
        percent={Math.round((answered / Math.max(sortedItems.length, 1)) * 100)}
        strokeColor="#788417"
        railColor="#ebe6d6"
      />

      <div className="edify-flashcard-stage">
        <Card
          className={`edify-flashcard${cardFlipped ? " is-flipped" : ""}${cardAnimationClass ? ` ${cardAnimationClass}` : ""}`}
          style={{ "--flashcard-drag-x": "0px" } as CSSProperties}
          role="button"
          tabIndex={0}
          onClick={toggleCurrentCard}
          onKeyDown={(event) => {
            if (event.key === "Enter" || event.key === " ") {
              event.preventDefault();
              toggleCurrentCard();
            }
          }}
        >
          <div className="edify-flashcard-perspective">
            <div className="edify-flashcard-flip">
              <div className="edify-flashcard-face edify-flashcard-front">
                <Space wrap>
                  <Tag color="blue">{item.level}</Tag>
                  <Tag>{item.topic}</Tag>
                </Space>
                <div>
                  <Typography.Text type="secondary">
                    Card {index + 1} of {sortedItems.length}
                  </Typography.Text>
                  <Typography.Title level={1} className="edify-flashcard-word">
                    {item.word}
                  </Typography.Title>
                  <Typography.Text type="secondary">
                    {item.pronunciationText || "No pronunciation yet"}
                  </Typography.Text>
                </div>
              </div>
              <div className="edify-flashcard-face edify-flashcard-back-face">
                <Space orientation="vertical" size={12} style={{ width: "100%" }}>
                  <Space wrap>
                    <Tag color="blue">{item.level}</Tag>
                    <Tag>{item.topic}</Tag>
                  </Space>
                  <div>
                    <Typography.Text type="secondary">
                      Card {index + 1} of {sortedItems.length}
                    </Typography.Text>
                    <Typography.Title level={2}>{item.word}</Typography.Title>
                    <Typography.Text type="secondary">{item.pronunciationText || "No pronunciation yet"}</Typography.Text>
                  </div>
                  <Typography.Paragraph className="edify-vocab-meaning">{item.meaning}</Typography.Paragraph>
                  {item.exampleSentence ? (
                    <Typography.Paragraph className="edify-vocab-example">{item.exampleSentence}</Typography.Paragraph>
                  ) : null}
                </Space>
              </div>
            </div>
          </div>
          {isSlidingOut && slideDirection === "known" ? (
            <div className="edify-flashcard-response-mark is-known">
              <CheckCircle2 size={54} />
            </div>
          ) : null}
          {isSlidingOut && slideDirection === "unknown" ? (
            <div className="edify-flashcard-response-mark is-unknown">
              <XCircle size={54} />
            </div>
          ) : null}
        </Card>
      </div>

      {coachMessage ? (
        <MascotCoach
          className="edify-flashcard-mascot"
          imageSize={62}
          message={coachMessage.message}
          title={coachMessage.title}
          tone={coachMessage.tone}
          variant="bubble"
        />
      ) : null}

      <div className="edify-flashcard-response-row">
        {(Object.keys(responseLabels) as NewFlashcardResponse[]).map((response) => (
          <Button
            key={response}
            type={normalizedResponse === response ? "primary" : "default"}
            disabled={responding || Boolean(item.response)}
            onClick={() => void submitResponse(response)}
          >
            {responseLabels[response]}
          </Button>
        ))}
      </div>

      <Space wrap style={{ justifyContent: "space-between", width: "100%" }}>
        <Typography.Text type="secondary">
          {answered} of {sortedItems.length} cards answered
        </Typography.Text>
        <Button type="primary" icon={<CheckCircle2 size={16} />} disabled={!complete} onClick={onComplete}>
          Complete session
        </Button>
      </Space>
    </Space>
  );
}
