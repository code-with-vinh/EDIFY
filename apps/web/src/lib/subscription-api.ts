import { apiRequest, PHASE2_ENDPOINTS } from "./api";

export type SubscriptionPlan = {
  id: number;
  code: string;
  name: string;
  durationDays: number;
  priceAmount: number;
  currency: string;
  benefits: string[];
};

export type UserSubscription = {
  status: "FREE" | "ACTIVE" | "EXPIRED" | "CANCELLED";
  active: boolean;
  currentPeriodStart: string | null;
  currentPeriodEnd: string | null;
  sourcePaymentOrderId: number | null;
};

export function listSubscriptionPlans() {
  return apiRequest<SubscriptionPlan[]>(PHASE2_ENDPOINTS.subscriptionPlans);
}

export function getCurrentSubscription(token: string) {
  return apiRequest<UserSubscription>(PHASE2_ENDPOINTS.currentSubscription, { token });
}
