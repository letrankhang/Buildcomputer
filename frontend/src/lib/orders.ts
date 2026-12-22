import type { components } from "./api-types";
import { http } from "./http";

export type Order = components["schemas"]["OrderResponse"];
export type OrderSummary = components["schemas"]["OrderSummary"];
export type PaymentMethod = Order["paymentMethod"];

export const orderKey = (code: string) => ["orders", code];

export async function getOrder(code: string): Promise<Order> {
  return (await http.get<Order>(`/orders/${code}`)).data;
}

export const isOrderCode = (code: string) => /^DH[2-9A-Z]{8}$/.test(code);

export const PAYMENT_METHODS: Record<PaymentMethod, string> = {
  COD: "Trả tiền khi nhận hàng",
  BANK_TRANSFER: "Chuyển khoản ngân hàng",
  ONLINE: "Thanh toán online",
};

export const ORDER_STATUSES: Record<Order["status"], string> = {
  PENDING: "Chờ xác nhận",
  PROCESSING: "Đang xử lý",
  SHIPPING: "Đang giao",
  DELIVERY_FAILED: "Giao không thành công",
  COMPLETED: "Hoàn thành",
  CANCELLED: "Đã hủy",
};

export const ASSEMBLY_STATUSES: Record<NonNullable<Order["assembly"]>, string> = {
  WAITING: "Chờ linh kiện",
  ASSEMBLING: "Đang lắp",
  TESTING: "Đang kiểm tra",
  PASSED: "Kiểm tra đạt",
  CANCELLED: "Đã hủy",
};

export const PAYMENT_STATUSES: Record<Order["paymentStatus"], string> = {
  UNPAID: "chưa thanh toán",
  PAID: "đã thanh toán",
  PARTLY_REFUNDED: "đã hoàn một phần",
  REFUNDED: "đã hoàn tiền",
};
