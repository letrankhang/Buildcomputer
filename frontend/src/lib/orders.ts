import type { components } from "./api-types";

export type Order = components["schemas"]["OrderResponse"];
export type PaymentMethod = Order["paymentMethod"];

export const orderKey = (code: string) => ["orders", code];

export const PAYMENT_METHODS: Record<PaymentMethod, string> = {
  COD: "Trả tiền khi nhận hàng",
  BANK_TRANSFER: "Chuyển khoản ngân hàng",
};
