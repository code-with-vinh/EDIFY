"use client";

import { useMemo, useState } from "react";
import Image from "next/image";

import type { AvatarEquipment } from "@/lib/avatar-api";

const categoryLayerOrder = [
  "BACKGROUND",
  "PET",
  "SHOES",
  "PANTS",
  "SHIRT",
  "FACE",
  "HAIR",
  "SET",
  "HAT",
  "ACCESSORY",
  "HAND_ITEM",
] as const;

/** All avatar artwork shares this square source canvas. */
const AVATAR_ARTBOARD_SIZE = 800;
const DEFAULT_AVATAR_BODY_SRC = "/char/body.png";

export function LayeredAvatar({
  equipment,
  size = 144,
}: {
  equipment: AvatarEquipment[];
  size?: number;
}) {
  const [failedUrls, setFailedUrls] = useState<Set<string>>(() => new Set());
  const layers = useMemo(
    () =>
      [...equipment]
        .map((entry) => ({
          category: entry.category,
          name: entry.item.name,
          url: entry.item.assetUrl || entry.item.previewUrl || "",
        }))
        .filter((entry) => entry.url && !failedUrls.has(entry.url))
        .sort(
          (left, right) =>
            categoryLayerOrder.indexOf(left.category) - categoryLayerOrder.indexOf(right.category),
        ),
    [equipment, failedUrls],
  );
  const backgroundLayers = layers.filter((layer) => layer.category === "BACKGROUND");
  const foregroundLayers = layers.filter((layer) => layer.category !== "BACKGROUND");

  return (
    <div
      className="edify-layered-avatar"
      style={{ width: size, height: size }}
      aria-label={layers.length ? "Current avatar appearance" : "Default avatar appearance"}
    >
      {backgroundLayers.map((layer) => (
        <Image
          key={`${layer.category}-${layer.url}`}
          src={layer.url}
          alt={layer.name}
          className="edify-layered-avatar-image edify-layered-avatar-background"
          width={AVATAR_ARTBOARD_SIZE}
          height={AVATAR_ARTBOARD_SIZE}
          sizes={`${size}px`}
          unoptimized
          onError={() =>
            setFailedUrls((current) => {
              const next = new Set(current);
              next.add(layer.url);
              return next;
            })
          }
        />
      ))}
      <Image
        src={DEFAULT_AVATAR_BODY_SRC}
        alt=""
        aria-hidden="true"
        className="edify-layered-avatar-image edify-layered-avatar-base"
        width={AVATAR_ARTBOARD_SIZE}
        height={AVATAR_ARTBOARD_SIZE}
        sizes={`${size}px`}
        priority={size >= 120}
      />
      {foregroundLayers.map((layer) => (
        <Image
          key={`${layer.category}-${layer.url}`}
          src={layer.url}
          alt={layer.name}
          className="edify-layered-avatar-image edify-layered-avatar-foreground"
          width={AVATAR_ARTBOARD_SIZE}
          height={AVATAR_ARTBOARD_SIZE}
          sizes={`${size}px`}
          unoptimized
          onError={() =>
            setFailedUrls((current) => {
              const next = new Set(current);
              next.add(layer.url);
              return next;
            })
          }
        />
      ))}
    </div>
  );
}
