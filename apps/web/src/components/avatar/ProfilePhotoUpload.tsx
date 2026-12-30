"use client";

import { useEffect, useState } from "react";
import { Button, Modal, Space, Typography, Upload } from "antd";
import { UploadCloud } from "lucide-react";

export function ProfilePhotoUpload({
  uploading,
  onConfirm,
}: {
  uploading: boolean;
  onConfirm: (file: File) => Promise<void>;
}) {
  const [file, setFile] = useState<File | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);

  useEffect(() => {
    return () => {
      if (previewUrl) {
        URL.revokeObjectURL(previewUrl);
      }
    };
  }, [previewUrl]);

  function closePreview() {
    if (uploading) {
      return;
    }
    setFile(null);
    setPreviewUrl(null);
  }

  async function confirmPhoto() {
    if (!file) {
      return;
    }
    try {
      await onConfirm(file);
      setFile(null);
      setPreviewUrl(null);
    } catch {
      // Keep the preview open so the user can retry or cancel.
    }
  }

  return (
    <>
      <Upload
        accept="image/png,image/jpeg,image/webp"
        showUploadList={false}
        beforeUpload={(nextFile) => {
          setFile(nextFile);
          setPreviewUrl(URL.createObjectURL(nextFile));
          return Upload.LIST_IGNORE;
        }}
      >
        <Button icon={<UploadCloud size={16} />}>Choose photo</Button>
      </Upload>

      <Modal
        open={Boolean(file && previewUrl)}
        title="Preview profile photo"
        onCancel={closePreview}
        closable={!uploading}
        mask={{ closable: !uploading }}
        footer={
          <Space>
            <Button onClick={closePreview} disabled={uploading}>
              Cancel
            </Button>
            <Button type="primary" loading={uploading} onClick={() => void confirmPhoto()}>
              Use this photo
            </Button>
          </Space>
        }
      >
        {previewUrl && file ? (
          <div className="edify-profile-photo-preview">
            {/* A local object URL is required here so the file can be reviewed before upload. */}
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img src={previewUrl} alt="Selected profile photo preview" />
            <Typography.Text strong>{file.name}</Typography.Text>
            <Typography.Text type="secondary">{(file.size / 1024).toFixed(1)} KB</Typography.Text>
          </div>
        ) : null}
      </Modal>
    </>
  );
}
