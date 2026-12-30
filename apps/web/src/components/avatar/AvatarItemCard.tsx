"use client";

import { Button, Card, Image, Space, Tag, Typography } from "antd";
import { CheckCircle2, Coins, Lock, Shirt } from "lucide-react";

import type { AvatarItem } from "@/lib/avatar-api";
import { BanhMiIcon } from "@/components/brand/BanhMiIcon";

export function AvatarItemCard({
  item,
  balance,
  busy,
  onBuy,
  onEquip,
}: {
  item: AvatarItem;
  balance: number;
  busy: boolean;
  onBuy: () => void;
  onEquip: () => void;
}) {
  const canAfford = balance >= item.price;
  return (
    <Card className="edify-avatar-item-card">
      <div className="edify-avatar-item-image">
        {item.previewUrl || item.assetUrl ? (
          <Image src={item.previewUrl || item.assetUrl} alt={item.name} preview={false} />
        ) : (
          <Shirt size={42} />
        )}
      </div>
      <Space orientation="vertical" size={8} style={{ width: "100%" }}>
        <div>
          <Typography.Text strong>{item.name}</Typography.Text>
          <Space wrap style={{ marginTop: 6 }}>
            <Tag>{item.category}</Tag>
            <Tag color="blue">{item.rarity}</Tag>
            {item.collection === "WORLD_CUP" ? <Tag color="gold">🏆 World Cup</Tag> : null}
          </Space>
        </div>
        <Typography.Text className="edify-avatar-price">
          <BanhMiIcon size={21} /> {item.price} Bánh Mì
        </Typography.Text>
        {item.equipped ? (
          <Button block disabled icon={<CheckCircle2 size={16} />}>
            Equipped
          </Button>
        ) : item.owned ? (
          <Button block type="primary" loading={busy} onClick={onEquip}>
            Equip
          </Button>
        ) : (
          <Button
            block
            type={canAfford ? "primary" : "default"}
            disabled={!canAfford}
            loading={busy}
            icon={!canAfford ? <Lock size={16} /> : undefined}
            onClick={onBuy}
          >
            {canAfford ? "Buy" : "Not enough Banh Mi"}
          </Button>
        )}
      </Space>
    </Card>
  );
}
