"use client";

import { Button, Card, Form, Input, Select, Space, Typography } from "antd";

import type {
  AccessLabel,
  AdminContentItem,
  AdminContentPayload,
  AdminContentType,
  QuestionContentInput,
} from "@/lib/admin-content-api";
import type { QuizSkill } from "@/lib/quiz-api";

const skillOptions: { value: QuizSkill; label: string }[] = [
  { value: "VOCABULARY", label: "Vocabulary" },
  { value: "GRAMMAR", label: "Grammar" },
  { value: "LISTENING", label: "Listening" },
  { value: "READING", label: "Reading" },
  { value: "GENERAL", label: "General" },
];

const accessOptions: { value: AccessLabel; label: string }[] = [
  { value: "FREE", label: "Free" },
  { value: "PREMIUM", label: "Premium" },
];

type QuestionFormValues = {
  prompt?: string;
  explanation?: string;
  skill?: QuizSkill;
  optionA?: string;
  optionB?: string;
  optionC?: string;
  optionD?: string;
  correctLabel?: "A" | "B" | "C" | "D";
};

type ContentEditorValues = {
  lessonTitle?: string;
  word?: string;
  meaning?: string;
  pronunciationText?: string;
  exampleSentence?: string;
  exampleSentenceMeaning?: string;
  title?: string;
  level?: string;
  topic?: string;
  explanationBlocks?: string;
  examples?: string;
  audioUrl?: string;
  transcript?: string;
  passageContent?: string;
  skill?: QuizSkill;
  description?: string;
  accessLabel?: AccessLabel;
  question?: QuestionFormValues;
};

type ContentEditorProps = {
  contentType: AdminContentType;
  initialItem?: AdminContentItem | null;
  submitting?: boolean;
  onSubmit: (payload: AdminContentPayload) => void;
};

function lines(value?: string | null) {
  return (value ?? "")
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter(Boolean);
}

function firstQuestion(item?: AdminContentItem | null): QuestionFormValues {
  const question = item?.questions?.[0];
  const options = question?.options ?? [];
  const correctOption = options[0];

  return {
    prompt: question?.prompt,
    explanation: question?.explanation ?? undefined,
    skill: item?.skill ?? "GENERAL",
    optionA: options.find((option) => option.label === "A")?.text,
    optionB: options.find((option) => option.label === "B")?.text,
    optionC: options.find((option) => option.label === "C")?.text,
    optionD: options.find((option) => option.label === "D")?.text,
    correctLabel: correctOption?.label === "B" || correctOption?.label === "C" || correctOption?.label === "D"
      ? correctOption.label
      : "A",
  };
}

function initialValues(contentType: AdminContentType, item?: AdminContentItem | null): ContentEditorValues {
  const base = {
    title: item?.title,
    level: item?.level ?? "A2",
    topic: item?.topic ?? "",
    accessLabel: item?.accessLabel ?? "FREE",
    question: firstQuestion(item),
  };

  if (contentType === "vocabulary") {
    return {
      ...base,
      lessonTitle: item?.lessonTitle ?? item?.title,
      word: item?.word,
      meaning: item?.meaning,
      pronunciationText: item?.pronunciationText ?? "",
      exampleSentence: item?.exampleSentence ?? "",
      exampleSentenceMeaning: item?.exampleSentenceMeaning ?? "",
    };
  }

  if (contentType === "grammar") {
    return {
      ...base,
      explanationBlocks: (item?.explanationBlocks ?? []).join("\n"),
      examples: (item?.examples ?? []).join("\n"),
    };
  }

  if (contentType === "listening") {
    return {
      ...base,
      audioUrl: item?.audioUrl ?? "",
      transcript: item?.transcript ?? "",
    };
  }

  if (contentType === "reading") {
    return {
      ...base,
      passageContent: item?.passageContent ?? "",
    };
  }

  return {
    ...base,
    skill: item?.skill ?? "GENERAL",
    description: item?.description ?? "",
  };
}

function toQuestion(values: ContentEditorValues): QuestionContentInput {
  const question = values.question ?? {};
  const correctLabel = question.correctLabel ?? "A";
  const optionText = {
    A: question.optionA ?? "",
    B: question.optionB ?? "",
    C: question.optionC ?? "",
    D: question.optionD ?? "",
  };

  return {
    prompt: question.prompt ?? "",
    skill: question.skill ?? values.skill ?? "GENERAL",
    topic: values.topic,
    explanation: question.explanation,
    options: (["A", "B", "C", "D"] as const).map((label) => ({
      label,
      text: optionText[label],
      correct: label === correctLabel,
    })),
  };
}

function toPayload(contentType: AdminContentType, values: ContentEditorValues): AdminContentPayload {
  if (contentType === "vocabulary") {
    return {
      lessonTitle: values.lessonTitle ?? "",
      word: values.word ?? "",
      meaning: values.meaning ?? "",
      pronunciationText: values.pronunciationText,
      exampleSentence: values.exampleSentence,
      exampleSentenceMeaning: values.exampleSentenceMeaning,
      level: values.level ?? "",
      topic: values.topic ?? "",
      accessLabel: values.accessLabel ?? "FREE",
    };
  }

  const questions = [toQuestion(values)];

  if (contentType === "grammar") {
    return {
      title: values.title ?? "",
      level: values.level ?? "",
      topic: values.topic ?? "",
      explanationBlocks: lines(values.explanationBlocks),
      examples: lines(values.examples),
      questions,
      accessLabel: values.accessLabel ?? "FREE",
    };
  }

  if (contentType === "listening") {
    return {
      title: values.title ?? "",
      level: values.level ?? "",
      topic: values.topic ?? "",
      audioUrl: values.audioUrl ?? "",
      transcript: values.transcript ?? "",
      questions,
      accessLabel: values.accessLabel ?? "FREE",
    };
  }

  if (contentType === "reading") {
    return {
      title: values.title ?? "",
      level: values.level ?? "",
      topic: values.topic ?? "",
      passageContent: values.passageContent ?? "",
      questions,
      accessLabel: values.accessLabel ?? "FREE",
    };
  }

  return {
    title: values.title ?? "",
    skill: values.skill ?? "GENERAL",
    topic: values.topic,
    level: values.level,
    description: values.description,
    questions,
    accessLabel: values.accessLabel ?? "FREE",
  };
}

export function ContentEditor({ contentType, initialItem, submitting = false, onSubmit }: ContentEditorProps) {
  const [form] = Form.useForm<ContentEditorValues>();
  const needsQuestion = contentType !== "vocabulary";

  return (
    <Form<ContentEditorValues>
      form={form}
      layout="vertical"
      initialValues={initialValues(contentType, initialItem)}
      onFinish={(values) => onSubmit(toPayload(contentType, values))}
    >
      <Space orientation="vertical" size={16} style={{ width: "100%" }}>
        {contentType === "vocabulary" ? (
          <>
            <Form.Item name="accessLabel" label="Access" rules={[{ required: true }]}>
              <Select options={accessOptions} />
            </Form.Item>
            <Form.Item name="lessonTitle" label="Lesson title" rules={[{ required: true }]}>
              <Input />
            </Form.Item>
            <Space wrap style={{ width: "100%" }}>
              <Form.Item name="word" label="Word" rules={[{ required: true }]} style={{ minWidth: 220 }}>
                <Input />
              </Form.Item>
              <Form.Item name="level" label="Level" rules={[{ required: true }]} style={{ minWidth: 120 }}>
                <Input />
              </Form.Item>
              <Form.Item name="topic" label="Topic" rules={[{ required: true }]} style={{ minWidth: 180 }}>
                <Input />
              </Form.Item>
            </Space>
            <Form.Item name="meaning" label="Meaning" rules={[{ required: true }]}>
              <Input.TextArea rows={3} />
            </Form.Item>
            <Form.Item name="pronunciationText" label="Pronunciation">
              <Input />
            </Form.Item>
            <Form.Item name="exampleSentence" label="Example sentence">
              <Input.TextArea rows={2} />
            </Form.Item>
            <Form.Item name="exampleSentenceMeaning" label="Example meaning">
              <Input.TextArea rows={2} />
            </Form.Item>
          </>
        ) : (
          <>
            <Space wrap style={{ width: "100%" }}>
              <Form.Item name="accessLabel" label="Access" rules={[{ required: true }]} style={{ minWidth: 140 }}>
                <Select options={accessOptions} />
              </Form.Item>
              <Form.Item name="title" label="Title" rules={[{ required: true }]} style={{ minWidth: 280 }}>
                <Input />
              </Form.Item>
              <Form.Item name="level" label="Level" rules={[{ required: contentType !== "quiz" }]} style={{ minWidth: 120 }}>
                <Input />
              </Form.Item>
              <Form.Item name="topic" label="Topic" rules={[{ required: contentType !== "quiz" }]} style={{ minWidth: 180 }}>
                <Input />
              </Form.Item>
              {contentType === "quiz" ? (
                <Form.Item name="skill" label="Skill" rules={[{ required: true }]} style={{ minWidth: 180 }}>
                  <Select options={skillOptions} />
                </Form.Item>
              ) : null}
            </Space>

            {contentType === "grammar" ? (
              <>
                <Form.Item name="explanationBlocks" label="Explanation blocks" rules={[{ required: true }]}>
                  <Input.TextArea rows={5} placeholder="One explanation block per line" />
                </Form.Item>
                <Form.Item name="examples" label="Examples">
                  <Input.TextArea rows={3} placeholder="One example per line" />
                </Form.Item>
              </>
            ) : null}

            {contentType === "listening" ? (
              <>
                <Form.Item name="audioUrl" label="Audio URL" rules={[{ required: true }]}>
                  <Input />
                </Form.Item>
                <Form.Item name="transcript" label="Transcript" rules={[{ required: true }]}>
                  <Input.TextArea rows={5} />
                </Form.Item>
              </>
            ) : null}

            {contentType === "reading" ? (
              <Form.Item name="passageContent" label="Passage" rules={[{ required: true }]}>
                <Input.TextArea rows={6} />
              </Form.Item>
            ) : null}

            {contentType === "quiz" ? (
              <Form.Item name="description" label="Description">
                <Input.TextArea rows={3} />
              </Form.Item>
            ) : null}
          </>
        )}

        {needsQuestion ? (
          <Card size="small" title="Practice question">
            <Form.Item name={["question", "prompt"]} label="Prompt" rules={[{ required: true }]}>
              <Input.TextArea rows={3} />
            </Form.Item>
            <Form.Item name={["question", "explanation"]} label="Explanation">
              <Input.TextArea rows={2} />
            </Form.Item>
            <Space wrap>
              <Form.Item name={["question", "optionA"]} label="Option A" rules={[{ required: true }]}>
                <Input />
              </Form.Item>
              <Form.Item name={["question", "optionB"]} label="Option B" rules={[{ required: true }]}>
                <Input />
              </Form.Item>
              <Form.Item name={["question", "optionC"]} label="Option C" rules={[{ required: true }]}>
                <Input />
              </Form.Item>
              <Form.Item name={["question", "optionD"]} label="Option D" rules={[{ required: true }]}>
                <Input />
              </Form.Item>
              <Form.Item name={["question", "correctLabel"]} label="Correct" rules={[{ required: true }]}>
                <Select
                  style={{ width: 110 }}
                  options={[
                    { value: "A", label: "A" },
                    { value: "B", label: "B" },
                    { value: "C", label: "C" },
                    { value: "D", label: "D" },
                  ]}
                />
              </Form.Item>
            </Space>
          </Card>
        ) : null}

        <Space style={{ justifyContent: "space-between", width: "100%" }}>
          <Typography.Text type="secondary">Draft changes can be edited until published.</Typography.Text>
          <Button type="primary" htmlType="submit" loading={submitting}>
            Save draft
          </Button>
        </Space>
      </Space>
    </Form>
  );
}
