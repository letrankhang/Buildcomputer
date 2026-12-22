import type { Order } from "@/lib/orders";

export const ORDER_STATUSES: Record<Order["status"], string> = {
  PENDING: "Chờ xác nhận",
  PROCESSING: "Đang xử lý",
  SHIPPING: "Đang giao",
  DELIVERY_FAILED: "Giao không thành công",
  COMPLETED: "Hoàn thành",
  CANCELLED: "Đã hủy",
};

export const PAYMENT_STATUSES: Record<Order["paymentStatus"], string> = {
  UNPAID: "chưa thanh toán",
  PAID: "đã thanh toán",
  REFUNDED: "đã hoàn tiền",
};
