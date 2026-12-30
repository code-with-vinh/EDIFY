"use client";

import { useEffect, useState } from "react";
import { Bookmark, CheckCircle2, Circle, Crown, Lock, Volume2 } from "lucide-react";
import Link from "next/link";
import { Button, Card, Modal, Pagination, Space, Tag, Typography } from "antd";

import { MascotCoach } from "@/components/mascot/MascotCoach";
import { PronounceButton } from "@/components/vocabulary/PronounceButton";
import type { VocabularyItem } from "@/lib/vocabulary-api";

export function VocabularyList({
  items,
  total,
  currentPage,
  pageSize,
  markingId,
  onPageChange,
  onMarkLearned,
  onBookmark,
  premiumActive,
}: {
  items: VocabularyItem[];
  total: number;
  currentPage: number;
  pageSize: number;
  markingId: number | null;
  onPageChange: (page: number, pageSize: number) => void;
  onMarkLearned: (id: number) => void;
  onBookmark: (id: number) => void;
  premiumActive: boolean;
}) {
  const [detailItem, setDetailItem] = useState<VocabularyItem | null>(null);
  const [premiumItem, setPremiumItem] = useState<VocabularyItem | null>(null);
  const [blurredPremiumId, setBlurredPremiumId] = useState<number | null>(null);
  const [flipped, setFlipped] = useState(false);

  useEffect(() => {
    if (!detailItem) {
      return;
    }

    const timeoutId = window.setTimeout(() => setFlipped(true), 120);
    return () => window.clearTimeout(timeoutId);
  }, [detailItem]);

  function openItem(item: VocabularyItem) {
    if (!item.isAccessible || (item.accessLabel === "PREMIUM" && !premiumActive)) {
      setBlurredPremiumId(item.id);
      setPremiumItem(item);
      return;
    }

    setFlipped(false);
    setDetailItem(item);
  }

  if (total === 0) {
    return (
      <MascotCoach
        message="No words match this filter yet. Try a wider level or topic and I will help you find a good set."
        title="No matching words"
        tone="empty"
        variant="empty"
      />
    );
  }

  return (
    <>
      <div className="edify-vocab-grid">
        {items.map((item) => (
          <Card
            className={`edify-vocab-card edify-vocab-card-summary${blurredPremiumId === item.id ? " is-premium-blurred" : ""}`}
            key={item.id}
            onClick={() => openItem(item)}
            onKeyDown={(event) => {
              if (event.key === "Enter" || event.key === " ") {
                event.preventDefault();
                openItem(item);
              }
            }}
            role="button"
            tabIndex={0}
          >
            <Space wrap>
              <Tag color="blue">{item.level}</Tag>
              <Tag>{item.topic}</Tag>
              {item.accessLabel === "PREMIUM" ? <Tag color="purple">Premium</Tag> : null}
              <Tag color={item.learned ? "green" : "default"}>{item.learned ? "Learned" : "New"}</Tag>
              {item.isBookmarked ? <Tag color="gold">Bookmarked</Tag> : null}
            </Space>

            <div>
              <Typography.Title className="edify-vocab-word" level={3}>
                {item.word}
              </Typography.Title>
              <Typography.Text type="secondary">
                <Volume2 size={14} style={{ marginRight: 6, verticalAlign: "text-bottom" }} />
                {item.pronunciationText || "No pronunciation yet"}
                <PronounceButton text={item.word} />
              </Typography.Text>
            </div>

            <Button
              aria-label={item.isBookmarked ? "Remove bookmark" : "Bookmark vocabulary"}
              className="edify-vocab-bookmark-button"
              icon={<Bookmark size={16} fill={item.isBookmarked ? "currentColor" : "none"} />}
              onClick={(event) => {
                event.stopPropagation();
                onBookmark(item.id);
              }}
            />

            {!item.isAccessible || (item.accessLabel === "PREMIUM" && !premiumActive) ? (
              <Typography.Text className="edify-vocab-card-hint" type="secondary">
                <Lock size={14} /> Tap to unlock detail
              </Typography.Text>
            ) : (
              <Typography.Text className="edify-vocab-card-hint" type="secondary">
                Tap to flip detail
              </Typography.Text>
            )}
          </Card>
        ))}
      </div>

      <div className="edify-pagination-row">
        <Typography.Text type="secondary">
          Showing {(currentPage - 1) * pageSize + 1}-{Math.min(currentPage * pageSize, total)} of {total} words
        </Typography.Text>
        <Pagination current={currentPage} pageSize={pageSize} total={total} onChange={onPageChange} showSizeChanger pageSizeOptions={[6, 8, 12, 16]} />
      </div>

      <Modal
        centered
        open={Boolean(detailItem)}
        footer={null}
        onCancel={() => setDetailItem(null)}
        width={560}
        destroyOnHidden
      >
        {detailItem ? (
          <div className="edify-vocab-detail-scene">
            <div className={`edify-vocab-detail-card${flipped ? " is-flipped" : ""}`}>
              <div className="edify-vocab-detail-face edify-vocab-detail-front">
                <Typography.Title level={2}>{detailItem.word}</Typography.Title>
                <Typography.Text type="secondary">{detailItem.pronunciationText}</Typography.Text>
                <Space wrap>
                  <Tag color="blue">{detailItem.level}</Tag>
                  <Tag>{detailItem.topic}</Tag>
                </Space>
              </div>
              <div className="edify-vocab-detail-face edify-vocab-detail-back">
                <Space orientation="vertical" size={14} style={{ width: "100%" }}>
                  <Space wrap>
                    <Tag color="blue">{detailItem.level}</Tag>
                    <Tag>{detailItem.topic}</Tag>
                    <Tag color={detailItem.learned ? "green" : "default"}>{detailItem.learned ? "Learned" : "New"}</Tag>
                  </Space>
                  <div>
                    <Typography.Text type="secondary">{detailItem.lessonTitle}</Typography.Text>
                    <Typography.Title level={2}>{detailItem.word}</Typography.Title>
                    <Typography.Text type="secondary">
                      <Volume2 size={14} style={{ marginRight: 6, verticalAlign: "text-bottom" }} />
                      {detailItem.pronunciationText || "No pronunciation yet"}
                    </Typography.Text>
                    <PronounceButton text={detailItem.word} />
                  </div>
                  <Typography.Paragraph className="edify-vocab-meaning">{detailItem.meaning ?? ""}</Typography.Paragraph>
                  {detailItem.exampleSentence ? (
                    <Typography.Paragraph className="edify-vocab-example">
                      {detailItem.exampleSentence}
                      <PronounceButton text={detailItem.exampleSentence} label="Play example sentence" />
                    </Typography.Paragraph>
                  ) : null}
                  {detailItem.exampleSentenceMeaning ? <Typography.Text type="secondary">{detailItem.exampleSentenceMeaning}</Typography.Text> : null}
                  <Space wrap>
                    <Button
                      type={detailItem.learned ? "default" : "primary"}
                      icon={detailItem.learned ? <CheckCircle2 size={16} /> : <Circle size={16} />}
                      loading={markingId === detailItem.id}
                      disabled={detailItem.learned}
                      onClick={() => onMarkLearned(detailItem.id)}
                    >
                      {detailItem.learned ? "Completed" : "Mark learned"}
                    </Button>
                    <Button icon={<Bookmark size={16} />} onClick={() => onBookmark(detailItem.id)}>
                      {detailItem.isBookmarked ? "Remove bookmark" : "Bookmark"}
                    </Button>
                  </Space>
                </Space>
              </div>
            </div>
          </div>
        ) : null}
      </Modal>

      <Modal
        centered
        open={Boolean(premiumItem)}
        footer={null}
        onCancel={() => {
          setPremiumItem(null);
          setBlurredPremiumId(null);
        }}
        width={460}
        destroyOnHidden
      >
        <Space orientation="vertical" size={16} style={{ width: "100%", textAlign: "center" }}>
          <div className="edify-premium-lock-icon">
            <Crown size={30} />
          </div>
          <Typography.Title level={3}>Unlock Premium vocabulary</Typography.Title>
          <Typography.Paragraph type="secondary">
            This card keeps the main word preview visible, but examples and meaning are reserved for Premium learners.
          </Typography.Paragraph>
          <Link href="/subscription">
            <Button type="primary" icon={<Crown size={16} />}>
              Subscribe Premium
            </Button>
          </Link>
        </Space>
      </Modal>
    </>
  );
}
