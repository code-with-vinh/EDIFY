"use client";

import { Button, Empty, Image, Space, Tag, Typography } from "antd";

import type { AvatarEquipment, AvatarItem, OwnedAvatarItem } from "@/lib/avatar-api";
import { LayeredAvatar } from "@/components/avatar/LayeredAvatar";

export function AvatarPreview({
  equipment,
  ownedItems,
  busyId,
  onEquip,
}: {
  equipment: AvatarEquipment[];
  ownedItems: OwnedAvatarItem[];
  busyId?: number | null;
  onEquip?: (item: AvatarItem) => void;
}) {
  const equippedIds = new Set(equipment.map((entry) => entry.item.id));

  return (
    <div className="edify-avatar-preview">
      <LayeredAvatar equipment={equipment} size={190} />
      <Space className="edify-avatar-preview-current" orientation="vertical" size={8}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Current avatar
        </Typography.Title>
        {equipment.length ? (
          <Space wrap>
            {equipment.map((entry) => (
              <Tag key={entry.category} color="green">
                {entry.category}: {entry.item.name}
              </Tag>
            ))}
          </Space>
        ) : null}
      </Space>
      <div className="edify-avatar-owned-panel">
        <Typography.Title level={4} style={{ margin: 0 }}>
          Owned items
        </Typography.Title>
        {ownedItems.length ? (
          <div className="edify-avatar-owned-list">
            {ownedItems.map(({ item }) => {
              const equipped = equippedIds.has(item.id);
              return (
                <div className="edify-avatar-owned-item" key={item.id}>
                  <Image
                    src={item.previewUrl || item.assetUrl}
                    alt={item.name}
                    preview={false}
                    width={48}
                    height={48}
                  />
                  <div className="edify-avatar-owned-copy">
                    <Typography.Text strong>{item.name}</Typography.Text>
                    <Typography.Text type="secondary">{item.category}</Typography.Text>
                  </div>
                  {equipped ? (
                    <Tag color="green">Equipped</Tag>
                  ) : (
                    <Button size="small" loading={busyId === item.id} onClick={() => onEquip?.(item)}>
                      Equip
                    </Button>
                  )}
                </div>
              );
            })}
          </div>
        ) : (
          <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="No owned items yet" />
        )}
      </div>
    </div>
  );
}
