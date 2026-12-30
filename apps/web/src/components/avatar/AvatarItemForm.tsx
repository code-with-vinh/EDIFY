"use client";

import { useEffect, useState } from "react";
import { Button, Col, Form, Image, Input, InputNumber, Row, Select, Space, Typography, Upload } from "antd";
import type { UploadFile } from "antd";
import { ImageUp } from "lucide-react";

import { avatarCategories } from "@/components/avatar/AvatarCategoryFilter";
import type { AvatarCategory, AvatarCollection, AvatarItem, AvatarItemInput, AvatarItemSubmission } from "@/lib/avatar-api";

const avatarCollectionOptions: { value: AvatarCollection | ""; label: string }[] = [
  { value: "", label: "None (regular set)" },
  { value: "WORLD_CUP", label: "World Cup" },
];

const maxFileSize = 5 * 1024 * 1024;
const avatarArtboardSize = 800;
const avatarArtboardLabel = `${avatarArtboardSize}x${avatarArtboardSize}`;

async function readImageSize(file: File) {
  const url = URL.createObjectURL(file);
  try {
    return await new Promise<{ width: number; height: number }>((resolve, reject) => {
      const image = document.createElement("img");
      image.onload = () => resolve({ width: image.naturalWidth, height: image.naturalHeight });
      image.onerror = () => reject(new Error("Could not read this image."));
      image.src = url;
    });
  } finally {
    URL.revokeObjectURL(url);
  }
}

export function AvatarItemForm({
  initial,
  defaultCategory,
  submitting,
  onSubmit,
}: {
  initial?: AvatarItem | null;
  defaultCategory?: AvatarCategory;
  submitting: boolean;
  onSubmit: (input: AvatarItemSubmission) => void;
}) {
  const [form] = Form.useForm<AvatarItemInput>();
  const watchedCategory = Form.useWatch("category", form) ?? defaultCategory ?? initial?.category;
  const [file, setFile] = useState<File | null>(null);
  const [fileList, setFileList] = useState<UploadFile[]>([]);
  const [previewUrl, setPreviewUrl] = useState<string | null>(initial?.previewUrl ?? initial?.assetUrl ?? null);
  const [dimensions, setDimensions] = useState<string | null>(initial ? "Uploaded image" : null);
  const [fileError, setFileError] = useState<string | null>(null);

  useEffect(() => {
    return () => {
      if (previewUrl?.startsWith("blob:")) {
        URL.revokeObjectURL(previewUrl);
      }
    };
  }, [previewUrl]);

  async function selectFile(nextFile: File) {
    setFileError(null);
    if (nextFile.type !== "image/png" || !nextFile.name.toLowerCase().endsWith(".png")) {
      setFileError("Choose a PNG image.");
      return Upload.LIST_IGNORE;
    }
    if (nextFile.size > maxFileSize) {
      setFileError("The image must be 5 MB or smaller.");
      return Upload.LIST_IGNORE;
    }
    try {
      const size = await readImageSize(nextFile);
      if (size.width !== avatarArtboardSize || size.height !== avatarArtboardSize) {
        setFileError(`The image must be exactly ${avatarArtboardLabel} pixels. Selected: ${size.width}x${size.height}.`);
        return Upload.LIST_IGNORE;
      }
      if (previewUrl?.startsWith("blob:")) {
        URL.revokeObjectURL(previewUrl);
      }
      setFile(nextFile);
      setFileList([{ uid: nextFile.name + nextFile.lastModified, name: nextFile.name, status: "done", size: nextFile.size, type: nextFile.type }]);
      setPreviewUrl(URL.createObjectURL(nextFile));
      setDimensions(`${avatarArtboardLabel} pixels`);
    } catch {
      setFileError("Could not read this image.");
      return Upload.LIST_IGNORE;
    }
    return false;
  }

  function removeFile() {
    if (previewUrl?.startsWith("blob:")) {
      URL.revokeObjectURL(previewUrl);
    }
    setFile(null);
    setFileList([]);
    setPreviewUrl(initial?.previewUrl ?? initial?.assetUrl ?? null);
    setDimensions(initial ? "Uploaded image" : null);
    return true;
  }

  function submit(values: AvatarItemInput) {
    if (!initial && !file) {
      setFileError(`Upload a ${avatarArtboardLabel} PNG image before saving the draft.`);
      return;
    }
    const collection = values.category === "SET" && values.collection ? values.collection : null;
    onSubmit({ ...values, collection, file: file ?? undefined });
  }

  return (
    <Form
      form={form}
      layout="vertical"
      initialValues={
        initial
          ? {
              name: initial.name,
              category: initial.category,
              rarity: initial.rarity,
              collection: initial.collection ?? "",
              price: initial.price,
            }
          : { category: defaultCategory, rarity: "COMMON", collection: "", price: 0 }
      }
      onFinish={(values) => submit(values as AvatarItemInput)}
    >
      <Form.Item name="name" label="Name" rules={[{ required: true }]}>
        <Input />
      </Form.Item>
      {defaultCategory === "SET" && !initial ? (
        <Typography.Paragraph type="secondary">
          Upload one transparent PNG containing the complete shirt, pants, and hat outfit aligned to the 800x800 avatar artboard.
        </Typography.Paragraph>
      ) : null}
      <Row gutter={[12, 0]}>
        <Col xs={24} sm={8}>
          <Form.Item name="category" label="Category" rules={[{ required: true }]}>
            <Select style={{ width: "100%" }} options={avatarCategories.map((value) => ({ value, label: value }))} />
          </Form.Item>
        </Col>
        <Col xs={24} sm={8}>
          <Form.Item name="rarity" label="Rarity" rules={[{ required: true }]}>
            <Select
              style={{ width: "100%" }}
              options={["COMMON", "RARE", "EPIC", "LEGENDARY"].map((value) => ({ value, label: value }))}
            />
          </Form.Item>
        </Col>
        <Col xs={24} sm={8}>
          <Form.Item name="price" label="Price" rules={[{ required: true }]}>
            <InputNumber min={0} style={{ width: "100%" }} />
          </Form.Item>
        </Col>
      </Row>
      {watchedCategory === "SET" ? (
        <Form.Item name="collection" label="Collection" tooltip="Group this set into a themed shop section. It still behaves like a normal outfit set when equipped.">
          <Select style={{ width: "100%" }} options={avatarCollectionOptions} />
        </Form.Item>
      ) : null}
      <Form.Item label={initial ? "Replace image (optional)" : "Item image"} required={!initial}>
        <Upload.Dragger
          accept="image/png"
          beforeUpload={selectFile}
          fileList={fileList}
          maxCount={1}
          onRemove={removeFile}
          showUploadList={{ showPreviewIcon: false }}
        >
          <ImageUp size={28} />
          <Typography.Text strong style={{ display: "block", marginTop: 8 }}>
            Select or drag a {avatarArtboardLabel} PNG here
          </Typography.Text>
          <Typography.Text type="secondary">Maximum file size: 5 MB</Typography.Text>
        </Upload.Dragger>
        {fileError ? <Typography.Text type="danger">{fileError}</Typography.Text> : null}
      </Form.Item>
      {previewUrl ? (
        <Space align="start" size={12} style={{ marginBottom: 20 }}>
          <Image src={previewUrl} alt="Avatar item preview" width={112} height={112} style={{ objectFit: "contain" }} />
          <Space orientation="vertical" size={2}>
            <Typography.Text strong>{file?.name ?? "Current Cloudinary image"}</Typography.Text>
            <Typography.Text type="secondary">{dimensions}</Typography.Text>
            {file ? <Typography.Text type="secondary">{(file.size / 1024).toFixed(1)} KB</Typography.Text> : null}
          </Space>
        </Space>
      ) : null}
      <Button type="primary" htmlType="submit" loading={submitting}>
        Save draft
      </Button>
    </Form>
  );
}
