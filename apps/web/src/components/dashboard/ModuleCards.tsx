"use client";

import { BookOpen, GraduationCap, Headphones, Library, ListChecks } from "lucide-react";
import Link from "next/link";
import type { ReactNode } from "react";
import { Button, Card, Col, Progress, Row, Space, Tag, Typography } from "antd";

import type { DashboardResponse, ModuleType } from "@/lib/progress-api";

const moduleMeta: Record<
  ModuleType,
  { label: string; href: string; icon: ReactNode; purpose: string; action: string; contentLabel: string }
> = {
  VOCABULARY: {
    label: "Vocabulary",
    href: "/vocabulary",
    icon: <Library size={18} />,
    purpose: "Flashcards, bookmarks, and review queue",
    action: "Study words",
    contentLabel: "words studied",
  },
  GRAMMAR: {
    label: "Grammar",
    href: "/grammar",
    icon: <GraduationCap size={18} />,
    purpose: "Complete lessons that match your level",
    action: "Continue grammar",
    contentLabel: "lessons completed",
  },
  LISTENING: {
    label: "Listening",
    href: "/listening",
    icon: <Headphones size={18} />,
    purpose: "Practice audio comprehension scores",
    action: "Practice listening",
    contentLabel: "lessons completed",
  },
  READING: {
    label: "Reading",
    href: "/reading",
    icon: <BookOpen size={18} />,
    purpose: "Improve passage accuracy and pacing",
    action: "Practice reading",
    contentLabel: "lessons completed",
  },
  QUIZ: {
    label: "Quiz",
    href: "/quiz",
    icon: <ListChecks size={18} />,
    purpose: "Check retention across recent lessons",
    action: "Take quiz",
    contentLabel: "quizzes attempted",
  },
};

export function ModuleCards({ dashboard }: { dashboard: DashboardResponse }) {
  return (
    <Space orientation="vertical" size={12} style={{ width: "100%" }}>
      <div>
        <Typography.Title level={4} style={{ marginBottom: 4 }}>
          Practice modules
        </Typography.Title>
        <Typography.Text type="secondary">Choose a module by what you want to improve next.</Typography.Text>
      </div>
      <Row gutter={[16, 16]}>
        {dashboard.modules.map((module) => {
          const meta = moduleMeta[module];
          const moduleProgress = dashboard.progress.modules.find((candidate) => candidate.module === module);
          const percent = moduleProgress?.completionPercentage ?? dashboard.progress.moduleCompletion[module] ?? 0;
          const completed = moduleProgress?.completedCount ?? dashboard.progress.completedLessonsByModule[module] ?? 0;
          const accessible = moduleProgress?.accessiblePublishedCount ?? 0;
          const recommended = dashboard.nextActivity.moduleType === module;

          return (
            <Col key={module} xs={24} md={12} xl={8}>
              <Card className="edify-module-card">
                <Space orientation="vertical" size={12} style={{ width: "100%" }}>
                  <Space align="center" style={{ justifyContent: "space-between", width: "100%" }}>
                    <Space>
                      {meta.icon}
                      <Typography.Text strong>{meta.label}</Typography.Text>
                    </Space>
                    {recommended ? <Tag color="green">Next</Tag> : null}
                  </Space>
                  <Typography.Text type="secondary">{meta.purpose}</Typography.Text>
                  <Progress percent={Math.round(percent)} size="small" strokeColor="#788417" railColor="#ebe6d6" />
                  <Typography.Text type="secondary">
                    {accessible ? `${Math.round(percent)}% - ${completed}/${accessible} ${meta.contentLabel}` : "No available content yet"}
                  </Typography.Text>
                  <Link href={meta.href}>
                    <Button>{meta.action}</Button>
                  </Link>
                </Space>
              </Card>
            </Col>
          );
        })}
      </Row>
    </Space>
  );
}
