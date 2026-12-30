import { apiRequest } from "./api";

export type CurrencyWallet = {
  id: number;
  userId: string;
  balance: number;
  totalEarned: number;
  totalSpent: number;
};

export type CurrencyTransaction = {
  id: number;
  type: "EARN" | "SPEND" | "REFUND" | "ADJUST";
  amount: number;
  sourceType: string | null;
  sourceId: number | null;
  description: string | null;
  balanceAfter: number;
  deduplicationKey: string | null;
  createdAt: string;
};

export function getCurrencyWallet(token: string) {
  return apiRequest<CurrencyWallet>("/api/v1/me/currency", { token });
}

export function getCurrencyTransactions(token: string) {
  return apiRequest<CurrencyTransaction[]>("/api/v1/me/currency/transactions", { token });
}
