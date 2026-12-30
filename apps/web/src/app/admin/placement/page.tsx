"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { Button, Card, Form, Input, InputNumber, Modal, Select, Space, Table, Tabs, Tag, Typography, message } from "antd";
import { Archive, CheckCircle2, Pencil, Plus } from "lucide-react";

import { AppShell } from "@/components/layout/AppShell";
import { getStoredToken, getStoredRoles } from "@/lib/auth";
import {
  activatePlacementQuestion,
  archivePlacementQuestion,
  createPlacementQuestion,
  listPlacementAudios,
  listPlacementPassages,
  listPlacementQuestions,
  savePlacementAudio,
  savePlacementPassage,
  type PlacementAudio,
  type PlacementPassage,
  type PlacementQuestionAdmin,
  type PlacementQuestionInput,
  updatePlacementQuestion,
} from "@/lib/placement-api";

const levels = ["A1", "A2", "B1", "B2", "C1", "C2"];

export default function AdminPlacementPage() {
  const router = useRouter();
  const [messageApi, contextHolder] = message.useMessage();
  const messageApiRef = useRef(messageApi);
  const [questions, setQuestions] = useState<PlacementQuestionAdmin[]>([]);
  const [passages, setPassages] = useState<PlacementPassage[]>([]);
  const [audios, setAudios] = useState<PlacementAudio[]>([]);
  const [questionOpen, setQuestionOpen] = useState(false);
  const [editingQuestionId, setEditingQuestionId] = useState<string | null>(null);
  const [passageOpen, setPassageOpen] = useState(false);
  const [audioOpen, setAudioOpen] = useState(false);
  const [questionForm] = Form.useForm();
  const [passageForm] = Form.useForm();
  const [audioForm] = Form.useForm();
  const isAdmin = getStoredRoles().includes("ADMIN");

  const load = useCallback(async () => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    try {
      const [nextQuestions, nextPassages, nextAudios] = await Promise.all([
        listPlacementQuestions(token),
        listPlacementPassages(token),
        listPlacementAudios(token),
      ]);
      setQuestions(nextQuestions);
      setPassages(nextPassages);
      setAudios(nextAudios);
    } catch {
      messageApi.error("Could not load placement content.");
    }
  }, [messageApi, router]);

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }

    Promise.all([
      listPlacementQuestions(token),
      listPlacementPassages(token),
      listPlacementAudios(token),
    ])
      .then(([nextQuestions, nextPassages, nextAudios]) => {
        setQuestions(nextQuestions);
        setPassages(nextPassages);
        setAudios(nextAudios);
      })
      .catch(() => messageApiRef.current.error("Could not load placement content."));
  }, [router]);

  async function saveQuestion(values: Record<string, unknown>) {
    const token = getStoredToken();
    if (!token) return;
    const options = String(values.options).split("\n").map((value) => value.trim()).filter(Boolean);
    const body: PlacementQuestionInput = {
      id: String(values.id),
      skill: values.skill as PlacementQuestionInput["skill"],
      level: values.level as PlacementQuestionInput["level"],
      type: values.type as PlacementQuestionInput["type"],
      passageId: values.passageId ? String(values.passageId) : null,
      audioId: values.audioId ? String(values.audioId) : null,
      question: String(values.question),
      options,
      answer: String(values.answer),
      explanation: String(values.explanation),
      difficulty: Number(values.difficulty),
      tags: String(values.tags ?? "").split(",").map((value) => value.trim()).filter(Boolean),
      estimatedTimeSec: Number(values.estimatedTimeSec),
    };
    try {
      if (editingQuestionId) {
        await updatePlacementQuestion(token, editingQuestionId, body);
        messageApi.success("Placement question updated.");
      } else {
        await createPlacementQuestion(token, body);
        messageApi.success("Placement question saved as draft.");
      }
      setQuestionOpen(false);
      setEditingQuestionId(null);
      questionForm.resetFields();
      await load();
    } catch {
      messageApi.error("Could not save the placement question.");
    }
  }

  function openNewQuestion() {
    setEditingQuestionId(null);
    questionForm.resetFields();
    questionForm.setFieldsValue({ difficulty: 2, estimatedTimeSec: 15, type: "MULTIPLE_CHOICE" });
    setQuestionOpen(true);
  }

  function openQuestion(question: PlacementQuestionAdmin) {
    setEditingQuestionId(question.id);
    questionForm.setFieldsValue({
      ...question,
      options: question.options.join("\n"),
      tags: question.tags.join(", "),
    });
    setQuestionOpen(true);
  }

  async function changeStatus(id: string, action: "activate" | "archive") {
    const token = getStoredToken();
    if (!token) return;
    try {
      if (action === "activate") await activatePlacementQuestion(token, id);
      else await archivePlacementQuestion(token, id);
      await load();
    } catch {
      messageApi.error("Could not change placement question status.");
    }
  }

  async function savePassage(values: PlacementPassage) {
    const token = getStoredToken();
    if (!token) return;
    await savePlacementPassage(token, values);
    setPassageOpen(false);
    passageForm.resetFields();
    await load();
  }

  async function saveAudio(values: PlacementAudio) {
    const token = getStoredToken();
    if (!token) return;
    await savePlacementAudio(token, values);
    setAudioOpen(false);
    audioForm.resetFields();
    await load();
  }

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={18} style={{ width: "100%" }}>
        <div>
          <Typography.Title level={2}>Placement content</Typography.Title>
          <Typography.Text type="secondary">Maintain the A1-C2 adaptive question bank, reading passages, and listening audio.</Typography.Text>
        </div>
        <Tabs items={[
          {
            key: "questions",
            label: `Questions (${questions.length})`,
            children: <Card extra={<Button icon={<Plus size={16} />} onClick={openNewQuestion}>New question</Button>}>
              <Table rowKey="id" dataSource={questions} pagination={{ pageSize: 12 }} columns={[
                { title: "ID", dataIndex: "id" },
                { title: "Skill", dataIndex: "skill" },
                { title: "Level", dataIndex: "level" },
                { title: "Status", dataIndex: "status", render: (value) => <Tag>{value}</Tag> },
                { title: "Question", dataIndex: "question", ellipsis: true },
                {
                  title: "Actions",
                  render: (_, row) => <Space>
                    <Button size="small" icon={<Pencil size={14} />} onClick={() => openQuestion(row)}>Edit</Button>
                    {isAdmin ? <>
                      <Button size="small" icon={<CheckCircle2 size={14} />} disabled={row.status === "ACTIVE"} onClick={() => void changeStatus(row.id, "activate")}>Activate</Button>
                      <Button size="small" icon={<Archive size={14} />} disabled={row.status === "ARCHIVED"} onClick={() => void changeStatus(row.id, "archive")}>Archive</Button>
                    </> : <Typography.Text type="secondary">Admin approval required</Typography.Text>}
                  </Space>,
                },
              ]} />
            </Card>,
          },
          {
            key: "passages",
            label: `Passages (${passages.length})`,
            children: <Card extra={<Button onClick={() => setPassageOpen(true)}>Add passage</Button>}>
              <Table rowKey="id" dataSource={passages} columns={[
                { title: "ID", dataIndex: "id" }, { title: "Level", dataIndex: "level" },
                { title: "Title", dataIndex: "title" }, { title: "Source", dataIndex: "source" },
              ]} />
            </Card>,
          },
          {
            key: "audio",
            label: `Audio (${audios.length})`,
            children: <Card extra={<Button onClick={() => setAudioOpen(true)}>Add audio</Button>}>
              <Table rowKey="id" dataSource={audios} columns={[
                { title: "ID", dataIndex: "id" }, { title: "Level", dataIndex: "level" },
                { title: "Title", dataIndex: "title" }, { title: "Duration", dataIndex: "durationSec", render: (value) => `${value}s` },
              ]} />
            </Card>,
          },
        ]} />
      </Space>

      <Modal title={editingQuestionId ? "Edit placement question" : "New placement question"} open={questionOpen} footer={null} onCancel={() => { setQuestionOpen(false); setEditingQuestionId(null); }} width={720}>
        <Form form={questionForm} layout="vertical" onFinish={saveQuestion} initialValues={{ difficulty: 2, estimatedTimeSec: 15, type: "MULTIPLE_CHOICE" }}>
          <Space wrap style={{ width: "100%" }}>
            <Form.Item name="id" label="Question ID" rules={[{ required: true }]}><Input disabled={Boolean(editingQuestionId)} /></Form.Item>
            <Form.Item name="skill" label="Skill" rules={[{ required: true }]}><Select style={{ width: 160 }} options={["VOCABULARY","GRAMMAR","READING","LISTENING"].map(value => ({ value, label: value }))} /></Form.Item>
            <Form.Item name="level" label="Level" rules={[{ required: true }]}><Select style={{ width: 100 }} options={levels.map(value => ({ value, label: value }))} /></Form.Item>
          </Space>
          <Form.Item name="type" label="Question type" rules={[{ required: true }]}><Select options={["MULTIPLE_CHOICE","CLOZE","READING_MCQ","LISTENING_MCQ"].map(value => ({ value, label: value }))} /></Form.Item>
          <Form.Item name="passageId" label="Passage"><Select allowClear options={passages.map(item => ({ value: item.id, label: `${item.id} - ${item.title}` }))} /></Form.Item>
          <Form.Item name="audioId" label="Audio"><Select allowClear options={audios.map(item => ({ value: item.id, label: `${item.id} - ${item.title}` }))} /></Form.Item>
          <Form.Item name="question" label="Question" rules={[{ required: true }]}><Input.TextArea /></Form.Item>
          <Form.Item name="options" label="Options, one per line" rules={[{ required: true }]}><Input.TextArea rows={4} /></Form.Item>
          <Form.Item name="answer" label="Correct answer" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="explanation" label="Explanation" rules={[{ required: true }]}><Input.TextArea /></Form.Item>
          <Space wrap>
            <Form.Item name="difficulty" label="Difficulty"><InputNumber min={1} max={6} /></Form.Item>
            <Form.Item name="estimatedTimeSec" label="Expected seconds"><InputNumber min={1} /></Form.Item>
          </Space>
          <Form.Item name="tags" label="Tags, comma separated"><Input /></Form.Item>
          <Button type="primary" htmlType="submit">{editingQuestionId ? "Save changes" : "Save draft"}</Button>
        </Form>
      </Modal>

      <Modal title="Add or replace passage" open={passageOpen} footer={null} onCancel={() => setPassageOpen(false)}>
        <Form form={passageForm} layout="vertical" onFinish={savePassage}>
          <Form.Item name="id" label="ID" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="level" label="Level" rules={[{ required: true }]}><Select options={levels.map(value => ({ value, label: value }))} /></Form.Item>
          <Form.Item name="title" label="Title" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="content" label="Passage" rules={[{ required: true }]}><Input.TextArea rows={6} /></Form.Item>
          <Form.Item name="source" label="Source"><Input /></Form.Item>
          <Button type="primary" htmlType="submit">Save passage</Button>
        </Form>
      </Modal>

      <Modal title="Add or replace audio metadata" open={audioOpen} footer={null} onCancel={() => setAudioOpen(false)}>
        <Form form={audioForm} layout="vertical" onFinish={saveAudio}>
          <Form.Item name="id" label="ID" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="level" label="Level" rules={[{ required: true }]}><Select options={levels.map(value => ({ value, label: value }))} /></Form.Item>
          <Form.Item name="title" label="Title" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="audioUrl" label="Audio URL" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="transcript" label="Transcript" rules={[{ required: true }]}><Input.TextArea rows={5} /></Form.Item>
          <Form.Item name="durationSec" label="Duration seconds" rules={[{ required: true }]}><InputNumber min={1} /></Form.Item>
          <Form.Item name="source" label="Source"><Input /></Form.Item>
          <Form.Item name="credit" label="Credit"><Input /></Form.Item>
          <Button type="primary" htmlType="submit">Save audio</Button>
        </Form>
      </Modal>
    </AppShell>
  );
}
