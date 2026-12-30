import { apiRequest, PHASE2_ENDPOINTS } from "./api";
import type { SubscriptionPlan } from "./subscription-api";

export type PaymentOrderStatus = "PENDING" | "CHECKOUT_OPENED" | "CANCELLED" | "FAILED" | "SUCCESS" | "EXPIRED";

export type PaymentOrder = {
  id: number;
  orderCode: string;
  plan: SubscriptionPlan;
  amount: number;
  currency: string;
  status: PaymentOrderStatus;
  providerReference: string | null;
  verificationSummary: string | null;
  createdAt: string;
  updatedAt: string;
};

export type SepayCheckoutData = {
  provider?: string;
  bankCode?: string;
  accountNumber?: string;
  amount?: number | string;
  description?: string;
  qrUrl?: string;
  [key: string]: unknown;
};

export type AdminSubscription = {
  userId: string;
  email: string;
  username: string;
  status: "FREE" | "ACTIVE" | "EXPIRED" | "CANCELLED";
  active: boolean;
  currentPeriodStart: string | null;
  currentPeriodEnd: string | null;
  sourcePaymentOrderId: number | null;
};

export type PaymentCreateResponse = {
  order: PaymentOrder;
  checkoutUrl: string;
  embeddedCheckoutData: SepayCheckoutData;
};

export function createSepayPayment(token: string, planId: number) {
  return apiRequest<PaymentCreateResponse>(PHASE2_ENDPOINTS.createSepayPayment, {
    token,
    method: "POST",
    body: { planId },
  });
}

export function getPaymentOrder(token: string, orderId: number) {
  return apiRequest<PaymentOrder>(`/api/v1/payments/orders/${orderId}`, { token });
}

export function listMyPayments(token: string) {
  return apiRequest<PaymentOrder[]>(PHASE2_ENDPOINTS.paymentHistory, { token });
}

export function listAdminPaymentOrders(token: string) {
  return apiRequest<PaymentOrder[]>(PHASE2_ENDPOINTS.adminPaymentOrders, { token });
}

export function listAdminSubscriptions(token: string) {
  return apiRequest<AdminSubscription[]>(PHASE2_ENDPOINTS.adminSubscriptions, { token });
}
