"use client";

import { Alert, Button, Popconfirm, Space, Tooltip } from "antd";
import { Archive, UploadCloud } from "lucide-react";

import type { RoleCode } from "@/lib/auth";
import { canPublishContent, type PublishStatus } from "@/lib/admin-content-api";

type ContentActionsProps = {
  roles: RoleCode[];
  status: PublishStatus;
  publishing?: boolean;
  archiving?: boolean;
  onPublish: () => void;
  onArchive: () => void;
};

export function ContentActions({
  roles,
  status,
  publishing = false,
  archiving = false,
  onPublish,
  onArchive,
}: ContentActionsProps) {
  const isAdmin = canPublishContent(roles);
  const isDraft = status === "DRAFT";
  const isArchived = status === "ARCHIVED";

  if (!isAdmin) {
    return (
      <Space orientation="vertical" size={8} style={{ width: "100%" }}>
        <Alert
          type="info"
          showIcon
          title="STAFF can save draft changes. Publishing and archiving require ADMIN access."
        />
        <Space>
          <Tooltip title="ADMIN role required">
            <Button icon={<UploadCloud size={16} />} disabled>
              Publish
            </Button>
          </Tooltip>
          <Tooltip title="ADMIN role required">
            <Button icon={<Archive size={16} />} disabled>
              Archive
            </Button>
          </Tooltip>
        </Space>
      </Space>
    );
  }

  return (
    <Space>
      <Popconfirm
        title="Publish this content?"
        description="Published content becomes visible to learners."
        okText="Publish"
        onConfirm={onPublish}
        disabled={!isDraft}
      >
        <Button type="primary" icon={<UploadCloud size={16} />} loading={publishing} disabled={!isDraft}>
          Publish
        </Button>
      </Popconfirm>
      <Popconfirm
        title="Archive this content?"
        description="Archived content is hidden from learner lists, while history remains stored."
        okText="Archive"
        okButtonProps={{ danger: true }}
        onConfirm={onArchive}
        disabled={isArchived}
      >
        <Button danger icon={<Archive size={16} />} loading={archiving} disabled={isArchived}>
          Archive
        </Button>
      </Popconfirm>
    </Space>
  );
}
