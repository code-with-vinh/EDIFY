"use client";

import { Card, Col, Progress, Row, Statistic } from "antd";

import type { VocabularyQuizResult } from "@/lib/vocabulary-quiz-api";

export function VocabularyQuizResultSummary({ result }: { result: VocabularyQuizResult }) {
  const score = Math.round(result.session.scorePercent ?? 0);

  return (
    <Card>
      <Row gutter={[16, 16]} align="middle">
        <Col xs={24} md={8}>
          <Progress type="circle" percent={score} strokeColor="#788417" railColor="#ebe6d6" />
        </Col>
        <Col xs={12} md={5}>
          <Statistic title="Correct" value={result.session.correctCount} />
        </Col>
        <Col xs={12} md={5}>
          <Statistic title="Wrong" value={result.session.wrongCount} />
        </Col>
        <Col xs={24} md={6}>
          <Statistic title="Questions" value={result.session.actualCount} />
        </Col>
      </Row>
    </Card>
  );
}
