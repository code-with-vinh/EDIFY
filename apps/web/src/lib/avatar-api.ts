import { apiRequest } from "./api";
import type { CurrencyWallet } from "./currency-api";

export type AvatarCategory =
  | "HAIR"
  | "FACE"
  | "SET"
  | "SHIRT"
  | "PANTS"
  | "SHOES"
  | "ACCESSORY"
  | "HAT"
  | "BACKGROUND"
  | "PET"
  | "HAND_ITEM";

export type AvatarRarity = "COMMON" | "RARE" | "EPIC" | "LEGENDARY";
export type AvatarItemStatus = "DRAFT" | "ACTIVE" | "ARCHIVED";
export type AvatarCollection = "WORLD_CUP";

export type AvatarItem = {
  id: number;
  name: string;
  category: AvatarCategory;
  rarity: AvatarRarity;
  collection: AvatarCollection | null;
  price: number;
  assetUrl: string;
  previewUrl: string | null;
  status: AvatarItemStatus;
  owned: boolean;
  equipped: boolean;
  createdAt: string;
  updatedAt: string;
};

export type AvatarEquipment = {
  category: AvatarCategory;
  item: AvatarItem;
  equippedAt: string;
};

export type OwnedAvatarItem = {
  id: number;
  item: AvatarItem;
  purchasePrice: number;
  purchasedAt: string;
};

export type AvatarCustomization = {
  wallet: CurrencyWallet;
  ownedItems: OwnedAvatarItem[];
  equipment: AvatarEquipment[];
};

export type AvatarPurchase = {
  item: AvatarItem;
  wallet: CurrencyWallet;
};

export type AvatarItemInput = {
  name: string;
  category: AvatarCategory;
  rarity: AvatarRarity;
  collection?: AvatarCollection | null;
  price: number;
};

export type AvatarItemSubmission = AvatarItemInput & {
  file?: File;
};

export function getAvatar(token: string) {
  return apiRequest<AvatarCustomization>("/api/v1/me/avatar", { token });
}

export function listAvatarItems(token: string, category?: AvatarCategory) {
  const query = category ? `?category=${category}` : "";
  return apiRequest<AvatarItem[]>(`/api/v1/avatar/items${query}`, { token });
}

export function listAvatarCollectionItems(token: string, collection: AvatarCollection) {
  return apiRequest<AvatarItem[]>(`/api/v1/avatar/items?collection=${collection}`, { token });
}

export function purchaseAvatarItem(token: string, itemId: number) {
  return apiRequest<AvatarPurchase>(`/api/v1/me/avatar/items/${itemId}/purchase`, {
    token,
    method: "POST",
  });
}

export function equipAvatarItem(token: string, itemId: number) {
  return apiRequest<AvatarCustomization>(`/api/v1/me/avatar/items/${itemId}/equip`, {
    token,
    method: "POST",
  });
}

export function unequipAvatarCategory(token: string, category: AvatarCategory) {
  return apiRequest<AvatarCustomization>(`/api/v1/me/avatar/equipment/${category}`, {
    token,
    method: "DELETE",
  });
}

export function listStaffAvatarItems(token: string) {
  return apiRequest<AvatarItem[]>("/api/v1/staff/avatar-items", { token });
}

function avatarItemFormData(input: AvatarItemSubmission) {
  const { file, ...metadata } = input;
  const formData = new FormData();
  formData.append("metadata", new Blob([JSON.stringify(metadata)], { type: "application/json" }));
  if (file) {
    formData.append("file", file);
  }
  return formData;
}

export function createStaffAvatarItem(token: string, input: AvatarItemSubmission) {
  return apiRequest<AvatarItem>("/api/v1/staff/avatar-items", {
    token,
    method: "POST",
    body: avatarItemFormData(input),
  });
}

export function updateStaffAvatarItem(token: string, id: number, input: AvatarItemSubmission) {
  return apiRequest<AvatarItem>(`/api/v1/staff/avatar-items/${id}`, {
    token,
    method: "PUT",
    body: avatarItemFormData(input),
  });
}

export function activateAvatarItem(token: string, id: number) {
  return apiRequest<AvatarItem>(`/api/v1/admin/avatar-items/${id}/activate`, {
    token,
    method: "POST",
  });
}

export function archiveAvatarItem(token: string, id: number) {
  return apiRequest<AvatarItem>(`/api/v1/admin/avatar-items/${id}/archive`, {
    token,
    method: "POST",
  });
}
