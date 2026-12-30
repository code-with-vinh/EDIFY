"use client";

import { BarChart3, Library, RotateCcw } from "lucide-react";
import { Card, Col, Progress, Row, Statistic, Typography } from "antd";

import type { ProgressSummary } from "@/lib/progress-api";

export function ProgressOverview({ progress }: { progress: ProgressSummary }) {
  const moduleAverage = progress.modules.length
    ? progress.modules.reduce((total, module) => total + module.completionPercentage, 0) / progress.modules.length
    : 0;

  return (
    <Row gutter={[16, 16]}>
      <Col xs={24} md={8}>
        <Card className="edify-color-card">
          <Statistic
            title="Vocabulary mastery"
            value={Math.round(progress.vocabulary.masteryPercentage)}
            suffix="%"
            prefix={<Library size={18} />}
          />
          <Typography.Text type="secondary">
            {progress.vocabulary.masteredWords} mastered from {progress.vocabulary.studiedWords} studied
          </Typography.Text>
        </Card>
      </Col>
      <Col xs={24} md={8}>
        <Card className="edify-color-card">
          <Statistic title="Review queue" value={progress.vocabulary.reviewQueueCount} prefix={<RotateCcw size={18} />} />
          <Typography.Text type="secondary">
            {progress.vocabulary.hardWords} hard words need earlier practice
          </Typography.Text>
        </Card>
      </Col>
      <Col xs={24} md={8}>
        <Card className="edify-color-card">
          <Statistic title="Module progress" value={Math.round(moduleAverage)} suffix="%" prefix={<BarChart3 size={18} />} />
          <Progress percent={Math.round(moduleAverage)} size="small" strokeColor="#788417" railColor="#ebe6d6" />
        </Card>
      </Col>
    </Row>
  );
}
