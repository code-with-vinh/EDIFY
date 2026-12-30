"use client";

import { Button, Card, Form, Select, Space, Statistic, Typography } from "antd";
import { Play } from "lucide-react";

import type {
  VocabularyQuizAvailableCount,
  VocabularyQuizOptions,
  VocabularyQuizSettings,
} from "@/lib/vocabulary-quiz-api";

const directionLabels: Record<string, string> = {
  WORD_TO_MEANING: "Word to meaning",
  MEANING_TO_WORD: "Meaning to word",
  MIXED: "Mixed",
};

const sourceLabels: Record<string, string> = {
  NEW_WORDS: "New words",
  REVIEW_WORDS: "Review words",
  BOOKMARKED_WORDS: "Bookmarked words",
  LEARNED_WORDS: "Learned words",
  ALL_ACCESSIBLE_WORDS: "All accessible words",
};

function filterOptions(values: string[], allLabel: string) {
  return values.map((value) => ({
    value,
    label: value === "ALL" ? allLabel : value,
  }));
}

export function VocabularyQuizSetupForm({
  options,
  availability,
  loadingAvailability,
  submitting,
  onValuesChange,
  onSubmit,
}: {
  options: VocabularyQuizOptions;
  availability: VocabularyQuizAvailableCount | null;
  loadingAvailability: boolean;
  submitting: boolean;
  onValuesChange: (values: VocabularyQuizSettings) => void;
  onSubmit: (values: VocabularyQuizSettings) => void;
}) {
  return (
    <Card>
      <Form<VocabularyQuizSettings>
        layout="vertical"
        initialValues={{
          direction: "MIXED",
          wordType: "ALL",
          level: "ALL",
          topic: "ALL",
          wordSource: "ALL_ACCESSIBLE_WORDS",
          requestedCount: 10,
        }}
        onValuesChange={(_, values) => onValuesChange(values)}
        onFinish={onSubmit}
      >
        <Form.Item label="Direction" name="direction" rules={[{ required: true, message: "Choose a direction" }]}>
          <Select options={options.directions.map((value) => ({ value, label: directionLabels[value] ?? value }))} />
        </Form.Item>
        <Form.Item label="Word type" name="wordType">
          <Select options={filterOptions(options.wordTypes, "All word types")} />
        </Form.Item>
        <Form.Item label="Level" name="level">
          <Select options={filterOptions(options.levels, "All levels")} />
        </Form.Item>
        <Form.Item label="Topic" name="topic">
          <Select options={filterOptions(options.topics, "All topics")} showSearch optionFilterProp="label" />
        </Form.Item>
        <Form.Item label="Word source" name="wordSource" rules={[{ required: true, message: "Choose a word source" }]}>
          <Select options={options.wordSources.map((value) => ({ value, label: sourceLabels[value] ?? value }))} />
        </Form.Item>
        <Form.Item label="Number of words" name="requestedCount" rules={[{ required: true, message: "Choose a size" }]}>
          <Select options={options.wordCounts.map((value) => ({ value, label: `${value} words` }))} />
        </Form.Item>

        <Space wrap size={18} style={{ justifyContent: "space-between", width: "100%" }}>
          <Statistic
            loading={loadingAvailability}
            title="Available"
            value={availability?.availableCount ?? 0}
            suffix={`/ ${availability?.requestedCount ?? 10}`}
          />
          <Space orientation="vertical" size={4}>
            {availability?.message ? <Typography.Text type="secondary">{availability.message}</Typography.Text> : null}
            <Button
              type="primary"
              htmlType="submit"
              icon={<Play size={16} />}
              loading={submitting}
              disabled={!availability?.canStart}
            >
              Start quiz
            </Button>
          </Space>
        </Space>
      </Form>
    </Card>
  );
}
