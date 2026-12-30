"use client";

import { Segmented } from "antd";

import type { AvatarCategory } from "@/lib/avatar-api";

export const avatarCategories: AvatarCategory[] = [
  "HAIR",
  "FACE",
  "SET",
  "SHIRT",
  "PANTS",
  "SHOES",
  "ACCESSORY",
  "HAT",
  "BACKGROUND",
  "PET",
  "HAND_ITEM",
];

export function AvatarCategoryFilter({
  value,
  onChange,
}: {
  value: AvatarCategory | "ALL";
  onChange: (value: AvatarCategory | "ALL") => void;
}) {
  return (
    <Segmented
      value={value}
      onChange={(next) => onChange(next as AvatarCategory | "ALL")}
      options={["ALL", ...avatarCategories]}
      block
    />
  );
}
