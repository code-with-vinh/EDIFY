"use client";

import { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { BookOpenCheck, ListChecks } from "lucide-react";
import { Button, Card, message, Select, Space, Statistic, Typography } from "antd";

import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { VocabularyList } from "@/components/vocabulary/VocabularyList";
import { ApiError } from "@/lib/api";
import { getStoredToken } from "@/lib/auth";
import { getMyProgress, type ProgressSummary } from "@/lib/progress-api";
import { getCurrentSubscription } from "@/lib/subscription-api";
import {
  getVocabularyFilterOptions,
  getVocabularyPage,
  markVocabularyLearned,
  toggleVocabularyBookmark,
  type VocabularyItem,
} from "@/lib/vocabulary-api";

type LearnedFilter = "all" | "learned" | "new";
type AccessFilter = "all" | "FREE" | "PREMIUM";

export default function VocabularyPage() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const [items, setItems] = useState<VocabularyItem[]>([]);
  const [totalItems, setTotalItems] = useState(0);
  const [levelOptions, setLevelOptions] = useState<string[]>([]);
  const [topicOptions, setTopicOptions] = useState<string[]>([]);
  const [progress, setProgress] = useState<ProgressSummary | null>(null);
  const [premiumActive, setPremiumActive] = useState(false);
  const [learnedFilter, setLearnedFilter] = useState<LearnedFilter>("all");
  const [accessFilter, setAccessFilter] = useState<AccessFilter>("all");
  const [levelFilter, setLevelFilter] = useState("all");
  const [topicFilter, setTopicFilter] = useState("all");
  const [currentPage, setCurrentPage] = useState(1);
  const [pageSize, setPageSize] = useState(8);
  const [loading, setLoading] = useState(true);
  const [markingId, setMarkingId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadVocabulary = useCallback(async () => {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    setLoading(true);

    try {
      const vocabularyPage = await getVocabularyPage(token, {
        learned: learnedFilter === "all" ? undefined : learnedFilter === "learned",
        level: levelFilter === "all" ? undefined : levelFilter,
        topic: topicFilter === "all" ? undefined : topicFilter,
        accessType: accessFilter === "all" ? undefined : accessFilter,
        page: currentPage - 1,
        size: pageSize,
      });
      setItems(vocabularyPage.content);
      setTotalItems(vocabularyPage.totalElements);
      setError(null);
    } catch {
      setError("Could not load vocabulary. Please sign in again.");
    } finally {
      setLoading(false);
    }
  }, [accessFilter, currentPage, learnedFilter, levelFilter, pageSize, router, topicFilter]);

  const loadDashboardData = useCallback(async () => {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    const [progressSummary, subscription, options] = await Promise.all([
      getMyProgress(token),
      getCurrentSubscription(token).catch(() => null),
      getVocabularyFilterOptions(token),
    ]);
    setProgress(progressSummary);
    setPremiumActive(Boolean(subscription?.active));
    setLevelOptions(options.levels);
    setTopicOptions(options.topics);
  }, [router]);

  useEffect(() => {
    const timeoutId = window.setTimeout(() => {
      loadVocabulary();
    }, 0);

    return () => window.clearTimeout(timeoutId);
  }, [loadVocabulary]);

  useEffect(() => {
    const timeoutId = window.setTimeout(() => {
      loadDashboardData().catch(() => setError("Could not load vocabulary. Please sign in again."));
    }, 0);

    return () => window.clearTimeout(timeoutId);
  }, [loadDashboardData]);

  async function handleMarkLearned(id: number) {
    const token = getStoredToken();

    if (!token) {
      router.replace("/login");
      return;
    }

    setMarkingId(id);

    try {
      await markVocabularyLearned(token, id);
      await Promise.all([loadVocabulary(), getMyProgress(token).then(setProgress)]);
    } catch {
      setError("Could not update learned state.");
    } finally {
      setMarkingId(null);
    }
  }

  async function handleBookmark(id: number) {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    try {
      const result = await toggleVocabularyBookmark(token, id);
      setItems((current) =>
        current.map((item) => (item.id === id ? { ...item, isBookmarked: result.bookmarked } : item)),
      );
      messageApi.success(result.bookmarked ? "Bookmark saved" : "Bookmark removed");
    } catch (error) {
      const details =
        error instanceof ApiError && typeof error.details === "object" && error.details !== null
          ? (error.details as { code?: string; message?: string })
          : null;
      if (details?.code === "PREMIUM_REQUIRED_FOR_BOOKMARK") {
        messageApi.warning(details.message ?? "This is a Premium vocabulary item. Upgrade to Premium to bookmark and review it later.");
        return;
      }
      messageApi.warning("Bookmark cannot be changed for this word.");
    }
  }

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2} style={{ marginBottom: 4 }}>
            Vocabulary lessons
          </Typography.Title>
          <Typography.Text type="secondary">Study published vocabulary and track learned words.</Typography.Text>
          <div style={{ marginTop: 12 }}>
            <Space wrap>
              <Link href="/vocabulary/quiz-practice">
                <Button type="primary" icon={<ListChecks size={16} />}>
                  Practice quiz
                </Button>
              </Link>
              <Link href="/vocabulary/learn">
                <Button icon={<BookOpenCheck size={16} />}>Start flashcards</Button>
              </Link>
            </Space>
          </div>
        </div>

        <Card>
          <Space wrap size={16}>
            <Statistic title="Learned words" value={progress?.learnedVocabularyCount ?? 0} />
            <Statistic title="Visible words" value={totalItems} />
            <Select
              value={accessFilter}
              style={{ width: 170 }}
              onChange={(value) => {
                setAccessFilter(value);
                setCurrentPage(1);
              }}
              options={[
                { value: "all", label: "All access" },
                { value: "FREE", label: "Free" },
                { value: "PREMIUM", label: "Premium" },
              ]}
            />
            <Select
              value={learnedFilter}
              style={{ width: 180 }}
              onChange={(value) => {
                setLearnedFilter(value);
                setCurrentPage(1);
              }}
              options={[
                { value: "all", label: "All words" },
                { value: "new", label: "New words" },
                { value: "learned", label: "Learned words" },
              ]}
            />
            <Select
              value={levelFilter}
              style={{ width: 150 }}
              onChange={(value) => {
                setLevelFilter(value);
                setCurrentPage(1);
              }}
              options={[
                { value: "all", label: "All levels" },
                ...levelOptions.map((level) => ({ value: level, label: level })),
              ]}
            />
            <Select
              value={topicFilter}
              style={{ width: 180 }}
              onChange={(value) => {
                setTopicFilter(value);
                setCurrentPage(1);
              }}
              options={[
                { value: "all", label: "All topics" },
                ...topicOptions.map((topic) => ({ value: topic, label: topic })),
              ]}
            />
          </Space>
        </Card>

        {error ? <ErrorState title={error} /> : null}
        {loading ? (
          <LoadingState label="Loading vocabulary" />
        ) : (
          <VocabularyList
            items={items}
            total={totalItems}
            currentPage={currentPage}
            pageSize={pageSize}
            markingId={markingId}
            onPageChange={(page, nextPageSize) => {
              setCurrentPage(page);
              setPageSize(nextPageSize);
            }}
            premiumActive={premiumActive}
            onMarkLearned={handleMarkLearned}
            onBookmark={handleBookmark}
          />
        )}
      </Space>
    </AppShell>
  );
}
