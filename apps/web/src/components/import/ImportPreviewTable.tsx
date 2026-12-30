"use client";

import { Input, Space, Table, Tag, Typography } from "antd";
import type { ColumnsType } from "antd/es/table";

import type { ImportPreviewRow } from "@/lib/import-api";

export function ImportPreviewTable({
  rows,
  corrections,
  onCorrectionChange,
}: {
  rows: ImportPreviewRow[];
  corrections: Record<number, string>;
  onCorrectionChange: (rowId: number, value: string) => void;
}) {
  const columns: ColumnsType<ImportPreviewRow> = [
    { title: "Row", dataIndex: "rowNumber", width: 80 },
    {
      title: "Status",
      width: 150,
      render: (_, row) => (
        <Space orientation="vertical" size={4}>
          <Tag color={row.status === "VALID" ? "green" : "red"}>{row.status}</Tag>
          {row.duplicateStatus !== "NONE" ? <Tag color="orange">{row.duplicateStatus}</Tag> : null}
        </Space>
      ),
    },
    {
      title: "Payload",
      render: (_, row) => (
        <Input.TextArea
          rows={6}
          value={corrections[row.id] ?? JSON.stringify(row.payload, null, 2)}
          onChange={(event) => onCorrectionChange(row.id, event.target.value)}
        />
      ),
    },
    {
      title: "Messages",
      width: 280,
      render: (_, row) => (
        <Space orientation="vertical" size={4}>
          {row.errors.map((error) => (
            <Typography.Text key={`${row.id}-${error.fieldName}-${error.errorCode}`} type="danger">
              {error.fieldName ? `${error.fieldName}: ` : ""}
              {error.message}
            </Typography.Text>
          ))}
          {row.warnings.map((warning) => (
            <Typography.Text key={`${row.id}-${warning}`} type="secondary">
              {warning}
            </Typography.Text>
          ))}
        </Space>
      ),
    },
  ];

  return <Table rowKey="id" columns={columns} dataSource={rows} pagination={{ pageSize: 8 }} scroll={{ x: 980 }} />;
}
