"use client";

import { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { Alert, Avatar as AntAvatar, Button, Empty, List, message, Modal, Space, Tag, Typography } from "antd";
import { Coins, RefreshCcw } from "lucide-react";

import { AvatarCategoryFilter } from "@/components/avatar/AvatarCategoryFilter";
import { AvatarItemCard } from "@/components/avatar/AvatarItemCard";
import { AvatarPreview } from "@/components/avatar/AvatarPreview";
import { ProfilePhotoUpload } from "@/components/avatar/ProfilePhotoUpload";
import { ErrorState } from "@/components/feedback/ErrorState";
import { LoadingState } from "@/components/feedback/LoadingState";
import { AppShell } from "@/components/layout/AppShell";
import { BanhMiIcon } from "@/components/brand/BanhMiIcon";
import { getStoredToken } from "@/lib/auth";
import { getCurrentUser, updateProfileAvatar, type UserProfile } from "@/lib/auth-api";
import {
  equipAvatarItem,
  getAvatar,
  listAvatarCollectionItems,
  listAvatarItems,
  purchaseAvatarItem,
  unequipAvatarCategory,
  type AvatarCategory,
  type AvatarCustomization,
  type AvatarItem,
} from "@/lib/avatar-api";
import { getCurrencyTransactions, type CurrencyTransaction } from "@/lib/currency-api";

export default function AvatarPage() {
  const router = useRouter();
  const [avatar, setAvatar] = useState<AvatarCustomization | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [items, setItems] = useState<AvatarItem[]>([]);
  const [worldCupItems, setWorldCupItems] = useState<AvatarItem[]>([]);
  const [transactions, setTransactions] = useState<CurrencyTransaction[]>([]);
  const [category, setCategory] = useState<AvatarCategory | "ALL">("ALL");
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [uploadingPhoto, setUploadingPhoto] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [messageApi, contextHolder] = message.useMessage();

  const token = typeof window === "undefined" ? null : getStoredToken();

  const equippedCategories = useMemo(() => avatar?.equipment.map((entry) => entry.category) ?? [], [avatar]);

  async function load(nextCategory = category) {
    const currentToken = getStoredToken();
    if (!currentToken) {
      router.replace("/login");
      return;
    }
    const [avatarResponse, itemResponse, worldCupResponse, transactionResponse] = await Promise.all([
      getAvatar(currentToken),
      listAvatarItems(currentToken, nextCategory === "ALL" ? undefined : nextCategory),
      listAvatarCollectionItems(currentToken, "WORLD_CUP"),
      getCurrencyTransactions(currentToken),
    ]);
    setAvatar(avatarResponse);
    setItems(itemResponse);
    setWorldCupItems(worldCupResponse);
    setTransactions(transactionResponse);
  }

  useEffect(() => {
    const currentToken = getStoredToken();
    if (!currentToken) {
      router.replace("/login");
      return;
    }
    Promise.all([
      getAvatar(currentToken),
      listAvatarItems(currentToken),
      listAvatarCollectionItems(currentToken, "WORLD_CUP"),
      getCurrencyTransactions(currentToken),
      getCurrentUser(currentToken),
    ])
      .then(([avatarResponse, itemResponse, worldCupResponse, transactionResponse, profileResponse]) => {
        setAvatar(avatarResponse);
        setItems(itemResponse);
        setWorldCupItems(worldCupResponse);
        setTransactions(transactionResponse);
        setProfile(profileResponse);
      })
      .catch(() => setError("Could not load avatar customization."))
      .finally(() => setLoading(false));
  }, [router]);

  async function buy(item: AvatarItem) {
    if (!token) {
      router.replace("/login");
      return;
    }
    const confirmed =
      item.price >= 100
        ? await new Promise<boolean>((resolve) =>
            Modal.confirm({
              title: "Buy avatar item?",
              content: `${item.name} costs ${item.price} Bánh Mì.`,
              onOk: () => resolve(true),
              onCancel: () => resolve(false),
            }),
          )
        : true;
    if (!confirmed) {
      return;
    }
    setBusyId(item.id);
    try {
      const purchase = await purchaseAvatarItem(token, item.id);
      setAvatar((current) => (current ? { ...current, wallet: purchase.wallet } : current));
      await load();
      messageApi.success("Item purchased");
    } catch {
      messageApi.error("Could not buy this item.");
    } finally {
      setBusyId(null);
    }
  }

  async function equip(item: AvatarItem) {
    if (!token) {
      router.replace("/login");
      return;
    }
    setBusyId(item.id);
    try {
      setAvatar(await equipAvatarItem(token, item.id));
      await load();
      window.dispatchEvent(new Event("edify-avatar-change"));
      messageApi.success("Avatar updated");
    } catch {
      messageApi.error("Could not equip this item.");
    } finally {
      setBusyId(null);
    }
  }

  async function unequip(categoryToClear: AvatarCategory) {
    if (!token) {
      router.replace("/login");
      return;
    }
    try {
      setAvatar(await unequipAvatarCategory(token, categoryToClear));
      await load();
      window.dispatchEvent(new Event("edify-avatar-change"));
    } catch {
      messageApi.error("Could not unequip this category.");
    }
  }

  async function uploadProfilePhoto(file: File) {
    if (!token) {
      router.replace("/login");
      return;
    }
    setUploadingPhoto(true);
    try {
      const updatedProfile = await updateProfileAvatar(token, file);
      setProfile(updatedProfile);
      window.dispatchEvent(new Event("edify-session-change"));
      messageApi.success("Profile photo updated");
    } catch {
      messageApi.error("Could not upload this profile photo.");
      throw new Error("Profile photo upload failed");
    } finally {
      setUploadingPhoto(false);
    }
  }

  if (loading) {
    return (
      <AppShell>
        <LoadingState label="Loading avatar shop" />
      </AppShell>
    );
  }

  if (error || !avatar) {
    return (
      <AppShell>
        <ErrorState title={error ?? "Avatar is unavailable."} />
      </AppShell>
    );
  }

  return (
    <AppShell>
      {contextHolder}
      <Space orientation="vertical" size={18} style={{ width: "100%" }}>
        <div className="edify-avatar-header">
          <div>
            <Typography.Title level={2} style={{ marginBottom: 4 }}>
              Avatar customization
            </Typography.Title>
            <Typography.Text type="secondary">Buy and equip items with earned Banh Mi.</Typography.Text>
          </div>
          <div className="edify-avatar-balance">
            <BanhMiIcon size={27} />
            {avatar.wallet.balance} Bánh Mì
          </div>
        </div>

        <div className="edify-avatar-profile-card">
          <div className="edify-avatar-profile-photo">
            <AntAvatar src={profile?.avatarUrl ?? undefined} size={88}>
              {profile?.username.charAt(0).toUpperCase() ?? "U"}
            </AntAvatar>
          </div>
          <div className="edify-avatar-profile-copy">
            <Typography.Title level={3} style={{ marginBottom: 4 }}>
              Profile photo
            </Typography.Title>
            <Typography.Text type="secondary">
              This image appears in your header, dashboard, leaderboard, friends, and public learner cards.
            </Typography.Text>
          </div>
          <ProfilePhotoUpload uploading={uploadingPhoto} onConfirm={uploadProfilePhoto} />
        </div>

        <AvatarPreview
          equipment={avatar.equipment}
          ownedItems={avatar.ownedItems}
          busyId={busyId}
          onEquip={(item) => void equip(item)}
        />

        {equippedCategories.length ? (
          <Space wrap>
            {equippedCategories.map((entry) => (
              <Button key={entry} size="small" onClick={() => unequip(entry)}>
                Unequip {entry}
              </Button>
            ))}
          </Space>
        ) : null}

        {worldCupItems.length ? (
          <div className="edify-avatar-collection">
            <div className="edify-avatar-collection-header">
              <Typography.Title level={3} style={{ marginBottom: 4 }}>
                🏆 World Cup
              </Typography.Title>
              <Typography.Text type="secondary">
                Limited World Cup outfit sets. Equip one to swap your full shirt, pants, and hat.
              </Typography.Text>
            </div>
            <div className="edify-avatar-grid">
              {worldCupItems.map((item) => (
                <AvatarItemCard
                  key={item.id}
                  item={item}
                  balance={avatar.wallet.balance}
                  busy={busyId === item.id}
                  onBuy={() => void buy(item)}
                  onEquip={() => void equip(item)}
                />
              ))}
            </div>
          </div>
        ) : null}

        <div className="edify-avatar-shop-toolbar">
          <AvatarCategoryFilter
            value={category}
            onChange={(next) => {
              setCategory(next);
              void load(next).catch(() => messageApi.error("Could not filter shop."));
            }}
          />
          <Button icon={<RefreshCcw size={16} />} onClick={() => load()}>
            Refresh
          </Button>
        </div>

        <Alert
          showIcon
          type="info"
          message="Only ACTIVE items appear here. Equipping a SET replaces the current shirt, pants, and hat; equipping any of those pieces removes the SET."
        />

        {items.length ? (
          <div className="edify-avatar-grid">
            {items.map((item) => (
              <AvatarItemCard
                key={item.id}
                item={item}
                balance={avatar.wallet.balance}
                busy={busyId === item.id}
                onBuy={() => void buy(item)}
                onEquip={() => void equip(item)}
              />
            ))}
          </div>
        ) : (
          <Empty description="No avatar items in this category" />
        )}

        <div className="edify-avatar-transactions">
          <Typography.Title level={3} style={{ marginBottom: 4 }}>
            Banh Mi history
          </Typography.Title>
          <List
            dataSource={transactions.slice(0, 8)}
            locale={{ emptyText: "No currency activity yet" }}
            renderItem={(transaction) => (
              <List.Item>
                <List.Item.Meta
                  title={
                    <Space wrap size={8}>
                      <Tag color={transaction.type === "SPEND" ? "red" : "green"}>{transaction.type}</Tag>
                      <Typography.Text strong>
                        {transaction.type === "SPEND" ? "-" : "+"}
                        {transaction.amount} Bánh Mì
                      </Typography.Text>
                    </Space>
                  }
                  description={
                    <Space direction="vertical" size={2}>
                      <Typography.Text type="secondary">
                        {transaction.description ?? transaction.sourceType ?? "Currency activity"}
                      </Typography.Text>
                      <Typography.Text type="secondary">
                        Balance after: {transaction.balanceAfter} · {formatTransactionTime(transaction.createdAt)}
                      </Typography.Text>
                    </Space>
                  }
                />
              </List.Item>
            )}
          />
        </div>
      </Space>
    </AppShell>
  );
}

function formatTransactionTime(value: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return "Recently";
  }
  return new Intl.DateTimeFormat("en", {
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(date);
}
