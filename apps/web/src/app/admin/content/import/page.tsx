"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Alert, Button, Card, Empty, message, Radio, Select, Space, Statistic, Steps, Table, Tag, Typography, Upload } from "antd";
import type { ColumnsType } from "antd/es/table";
import type { UploadFile } from "antd/es/upload/interface";
import { ArrowRight, FileUp, History } from "lucide-react";

import { ErrorState } from "@/components/feedback/ErrorState";
import { AppShell } from "@/components/layout/AppShell";
import { ImportPreviewTable } from "@/components/import/ImportPreviewTable";
import { canManageDrafts, type AccessLabel } from "@/lib/admin-content-api";
import { getStoredRoles, getStoredToken } from "@/lib/auth";
import {
  confirmImport,
  previewImport,
  type ImportContentType,
  type ImportConfirmResponse,
  type ImportMode,
  type ImportPreviewResponse,
} from "@/lib/import-api";

const contentTypes: { value: ImportContentType; label: string }[] = [
  { value: "VOCABULARY", label: "Vocabulary" },
  { value: "GRAMMAR", label: "Grammar" },
  { value: "LISTENING", label: "Listening" },
  { value: "READING", label: "Reading" },
  { value: "QUIZ", label: "Quiz" },
];

type CreatedDraft = ImportConfirmResponse["createdDrafts"][number];

const importGuidance: Record<
  ImportContentType,
  {
    required: string[];
    recommended: string[];
    aliases: string[];
    example: string;
    note: string;
  }
> = {
  VOCABULARY: {
    required: ["word", "meaning", "pronunciationText", "exampleSentence", "exampleSentenceMeaning", "level"],
    recommended: ["lessonTitle", "topic"],
    aliases: ["term/tu -> word", "meaning_vi/nghia -> meaning", "ipa/phonetic/phien_am -> pronunciationText", "example/vi_du -> exampleSentence"],
    example: "lessonTitle, word, meaning, pronunciationText, exampleSentence, exampleSentenceMeaning, level, topic",
    note: "Each row becomes one vocabulary DRAFT. Duplicate checks use the word.",
  },
  GRAMMAR: {
    required: ["title", "level", "explanation"],
    recommended: ["topic", "examples", "questionText", "optionA", "optionB", "correctAnswer"],
    aliases: ["name -> title", "cefr/do_kho -> level", "explanation_blocks -> explanation", "question/cau_hoi -> questionText", "answer_key/dap_an -> correctAnswer"],
    example: "title, level, topic, explanation, examples, questionText, optionA, optionB, optionC, correctAnswer",
    note: "Rows with the same title are grouped into one grammar lesson. If a row includes any question field, it must include questionText, at least two options, and a correctAnswer matching A-D or exact option text.",
  },
  LISTENING: {
    required: ["title", "level", "transcript"],
    recommended: ["topic", "audioUrl", "questionText", "optionA", "optionB", "correctAnswer"],
    aliases: ["audio/audio_link -> audioUrl", "prompt/cau_hoi -> questionText", "answer_a -> optionA", "answer_key/dap_an -> correctAnswer"],
    example: "title, level, topic, audioUrl, transcript, questionText, optionA, optionB, correctAnswer",
    note: "Rows with the same title are grouped into one listening lesson. Missing audioUrl is allowed for import, but ADMIN cannot publish until audio is added.",
  },
  READING: {
    required: ["title", "level", "passageContent"],
    recommended: ["topic", "questionText", "optionA", "optionB", "correctAnswer"],
    aliases: ["passage/reading_passage/noi_dung_bai_doc -> passageContent", "prompt/cau_hoi -> questionText", "answer_key/dap_an -> correctAnswer"],
    example: "title, level, topic, passageContent, questionText, optionA, optionB, optionC, correctAnswer",
    note: "Rows with the same title are grouped into one reading lesson. If a row includes any question field, the question bundle must be complete.",
  },
  QUIZ: {
    required: ["title", "skill", "questionText", "correctAnswer", "optionA + optionB or options"],
    recommended: ["topic", "level", "description", "optionC", "optionD"],
    aliases: ["name -> title", "question/prompt/cau_hoi -> questionText", "correct_label/answer_key/dap_an -> correctAnswer", "a/b/c/d -> optionA/B/C/D"],
    example: "title, skill, topic, level, questionText, optionA, optionB, optionC, optionD, correctAnswer",
    note: "Rows with the same title are grouped into one quiz. Skill must be VOCABULARY, GRAMMAR, LISTENING, READING, or GENERAL. Options can be A. text|B. text; correctAnswer must match A-D or exact option text.",
  },
};

function toAdminContentType(contentType: string) {
  return contentType.toLowerCase();
}

export default function ImportContentPage() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const [allowed, setAllowed] = useState(false);
  const [contentType, setContentType] = useState<ImportContentType>("VOCABULARY");
  const [mode, setMode] = useState<ImportMode>("PARTIAL");
  const [accessLabel, setAccessLabel] = useState<AccessLabel>("FREE");
  const [fileList, setFileList] = useState<UploadFile[]>([]);
  const [preview, setPreview] = useState<ImportPreviewResponse | null>(null);
  const [createdDrafts, setCreatedDrafts] = useState<CreatedDraft[]>([]);
  const [corrections, setCorrections] = useState<Record<number, string>>({});
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const timeoutId = window.setTimeout(() => {
      const token = getStoredToken();
      const roles = getStoredRoles();
      if (!token) {
        router.replace("/login");
        return;
      }
      setAllowed(canManageDrafts(roles));
    }, 0);

    return () => window.clearTimeout(timeoutId);
  }, [router]);

  const selectedFile = fileList[0]?.originFileObj;
  const guidance = importGuidance[contentType];
  const changedCorrections = useMemo(
    () =>
      Object.entries(corrections)
        .map(([rowId, value]) => {
          try {
            return { rowId: Number(rowId), correctedPayload: JSON.parse(value) as Record<string, unknown> };
          } catch {
            return null;
          }
        })
        .filter((item): item is { rowId: number; correctedPayload: Record<string, unknown> } => Boolean(item)),
    [corrections],
  );

  const importStep = createdDrafts.length ? 2 : preview ? 1 : 0;

  function handleContentTypeChange(nextContentType: ImportContentType) {
    setContentType(nextContentType);
    setPreview(null);
    setCreatedDrafts([]);
    setCorrections({});
    setError(null);
  }

  function handleFileChange(nextFileList: UploadFile[]) {
    setFileList(nextFileList);
    setPreview(null);
    setCreatedDrafts([]);
    setCorrections({});
    setError(null);
  }

  async function createPreview() {
    const token = getStoredToken();
    if (!token || !selectedFile) {
      return;
    }

    setBusy(true);
    try {
      const response = await previewImport(token, contentType, selectedFile);
      setPreview(response);
      setCreatedDrafts([]);
      setCorrections({});
      setError(null);
      messageApi.success("Preview ready for review");
    } catch {
      setError("Could not preview this import file. Check the file type, size, and template fields.");
    } finally {
      setBusy(false);
    }
  }

  async function confirmPreview() {
    const token = getStoredToken();
    if (!token || !preview) {
      return;
    }

    setBusy(true);
    try {
      const response = await confirmImport(token, preview.job.id, mode, accessLabel, changedCorrections);
      setPreview({ job: response.job, rows: response.failedRows });
      setCreatedDrafts(response.createdDrafts);
      setCorrections({});
      setError(null);
      messageApi.success(`${response.createdDrafts.length} drafts sent to admin review`);
    } catch {
      setError("Could not send this import for admin review. Strict mode requires all rows to be valid and non-duplicate.");
    } finally {
      setBusy(false);
    }
  }

  const createdDraftColumns: ColumnsType<CreatedDraft> = [
    { title: "Type", dataIndex: "contentType", render: (value) => String(value).toUpperCase() },
    { title: "Draft ID", dataIndex: "contentId", width: 140 },
    {
      title: "Access",
      dataIndex: "accessLabel",
      width: 120,
      render: (value: AccessLabel) => <Tag color={value === "PREMIUM" ? "purple" : "green"}>{value}</Tag>,
    },
    {
      title: "Review",
      key: "review",
      width: 180,
      render: (_, draft) => (
        <Link href={`/admin/content?type=${toAdminContentType(draft.contentType)}`}>
          <Button icon={<ArrowRight size={16} />}>Open list</Button>
        </Link>
      ),
    },
  ];

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={20} style={{ width: "100%" }}>
        <Space style={{ width: "100%", justifyContent: "space-between" }} wrap>
          <div>
            <Typography.Title level={2} style={{ marginBottom: 4 }}>
              Import content
            </Typography.Title>
            <Typography.Text type="secondary">Upload files, review parsed rows, choose Free or Premium, then send drafts for admin approval.</Typography.Text>
          </div>
          <Link href="/admin/content/import/jobs">
            <Button icon={<History size={16} />}>History</Button>
          </Link>
        </Space>

        {!allowed ? (
          <ErrorState title="This page requires STAFF or ADMIN access." />
        ) : (
          <>
            <Card>
              <Space wrap size={16}>
                <Select value={contentType} options={contentTypes} style={{ width: 180 }} onChange={handleContentTypeChange} />
                <Upload
                  accept=".xlsx,.docx,.txt"
                  maxCount={1}
                  fileList={fileList}
                  beforeUpload={() => false}
                  onChange={({ fileList: nextFileList }) => handleFileChange(nextFileList)}
                >
                  <Button icon={<FileUp size={16} />}>Select file</Button>
                </Upload>
                <Button type="primary" loading={busy} disabled={!selectedFile} onClick={createPreview}>
                  Preview
                </Button>
              </Space>
            </Card>

            <Alert
              type="info"
              showIcon
              title="Preview first, classify access later"
              description="Staff reviews parsed rows before choosing Free or Premium. Sending the import creates DRAFT content only; ADMIN still reviews and publishes the drafts."
            />

            <Card title={`${contentTypes.find((item) => item.value === contentType)?.label} file structure`}>
              <Space orientation="vertical" size={14} style={{ width: "100%" }}>
                <Space direction="vertical" size={6}>
                  <Typography.Text strong>Required fields</Typography.Text>
                  <Space wrap>
                    {guidance.required.map((field) => (
                      <Tag color="green" key={field}>
                        {field}
                      </Tag>
                    ))}
                  </Space>
                </Space>
                <Space direction="vertical" size={6}>
                  <Typography.Text strong>Recommended fields</Typography.Text>
                  <Space wrap>
                    {guidance.recommended.map((field) => (
                      <Tag key={field}>{field}</Tag>
                    ))}
                  </Space>
                </Space>
                <Space direction="vertical" size={6}>
                  <Typography.Text strong>Accepted aliases</Typography.Text>
                  <Typography.Text type="secondary">{guidance.aliases.join(" | ")}</Typography.Text>
                </Space>
                <Space direction="vertical" size={6}>
                  <Typography.Text strong>XLSX/DOCX header example</Typography.Text>
                  <Typography.Text code>{guidance.example}</Typography.Text>
                </Space>
                <Alert
                  type="success"
                  showIcon
                  title="TXT format"
                  description={`Use one row per line with key=value pairs separated by semicolons. Example: ${guidance.example
                    .split(", ")
                    .slice(0, 4)
                    .map((field) => `${field}=...`)
                    .join("; ")}`}
                />
                <Typography.Text type="secondary">{guidance.note}</Typography.Text>
              </Space>
            </Card>

            {error ? <ErrorState title={error} /> : null}

            {preview ? (
              <Space orientation="vertical" size={16} style={{ width: "100%" }}>
                <Card>
                  <Steps
                    current={importStep}
                    items={[
                      { title: "Import file", description: selectedFile?.name ?? "Choose a file" },
                      { title: "Review rows", description: `${preview.job.validRows} valid / ${preview.job.invalidRows} invalid` },
                      { title: "Admin approval", description: createdDrafts.length ? `${createdDrafts.length} draft(s) sent` : "Choose access and send" },
                    ]}
                  />
                </Card>
                <Card>
                  <Space wrap size={20}>
                    <Statistic title="Rows" value={preview.job.totalRows} />
                    <Statistic title="Valid" value={preview.job.validRows} />
                    <Statistic title="Invalid" value={preview.job.invalidRows} />
                    <Statistic title="Duplicates" value={preview.job.duplicateRows} />
                    <Radio.Group value={mode} onChange={(event) => setMode(event.target.value)}>
                      <Radio.Button value="PARTIAL">Partial</Radio.Button>
                      <Radio.Button value="STRICT">Strict</Radio.Button>
                    </Radio.Group>
                    <Select<AccessLabel>
                      aria-label="Access classification"
                      value={accessLabel}
                      style={{ width: 180 }}
                      onChange={setAccessLabel}
                      options={[
                        { value: "FREE", label: "Free content" },
                        { value: "PREMIUM", label: "Premium content" },
                      ]}
                    />
                    <Button type="primary" loading={busy} onClick={confirmPreview}>
                      Send to admin review
                    </Button>
                  </Space>
                </Card>
                {createdDrafts.length ? (
                  <Card
                    title="Drafts sent for admin review"
                    extra={
                      <Link href={`/admin/content?type=${toAdminContentType(createdDrafts[0].contentType)}`}>
                        <Button type="primary" icon={<ArrowRight size={16} />}>
                          Open review list
                        </Button>
                      </Link>
                    }
                  >
                    <Table
                      rowKey={(draft) => `${draft.contentType}-${draft.contentId}`}
                      columns={createdDraftColumns}
                      dataSource={createdDrafts}
                      pagination={false}
                    />
                  </Card>
                ) : null}
                {preview.rows.length ? (
                  <ImportPreviewTable
                    rows={preview.rows}
                    corrections={corrections}
                    onCorrectionChange={(rowId, value) => setCorrections((current) => ({ ...current, [rowId]: value }))}
                  />
                ) : (
                  <Empty description="Import finished without failed rows" />
                )}
              </Space>
            ) : null}
          </>
        )}
      </Space>
    </AppShell>
  );
}
