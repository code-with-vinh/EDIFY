"use client";

import { Button, Card, Space, Tag, Typography } from "antd";
import { BookOpenCheck, RotateCcw } from "lucide-react";
import Link from "next/link";

import { MascotCoach } from "@/components/mascot/MascotCoach";
import type { VocabularyQuizWrongWord } from "@/lib/vocabulary-quiz-api";

export function VocabularyQuizWrongWordsPanel({
  words,
  retrying,
  onRetry,
}: {
  words: VocabularyQuizWrongWord[];
  retrying: boolean;
  onRetry: () => void;
}) {
  return (
    <Card title="Words to review">
      {words.length ? (
        <Space orientation="vertical" size={12} style={{ width: "100%" }}>
          {words.map((word) => (
            <div className="edify-score-row" key={word.vocabularyId}>
              <Space orientation="vertical" size={0}>
                <Typography.Text strong>{word.word}</Typography.Text>
                <Typography.Text type="secondary">{word.meaning}</Typography.Text>
              </Space>
              <Tag>{word.status ?? "REVIEW"}</Tag>
            </div>
          ))}
          <Space wrap>
            <Button type="primary" icon={<RotateCcw size={16} />} loading={retrying} onClick={onRetry}>
              Retry wrong words
            </Button>
            <Link href="/vocabulary/learn">
              <Button icon={<BookOpenCheck size={16} />}>Review with flashcards</Button>
            </Link>
          </Space>
        </Space>
      ) : (
        <MascotCoach
          imageSize={58}
          message="No wrong words here. Nice work keeping this set clean."
          title="Clean run"
          tone="success"
          variant="empty"
        />
      )}
    </Card>
  );
}
