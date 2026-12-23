import type { components } from "./api-types";

export type ParcelStep = components["schemas"]["ParcelStep"];

export const PARCEL_STATUSES: Record<ParcelStep["status"], string> = {
  PICKED_UP: "Hãng đã lấy hàng",
  IN_TRANSIT: "Đang chuyển tới khu vực của bạn",
  DELIVERING: "Đang giao tới người nhận",
  DELIVERED: "Đã giao",
  FAILED: "Giao chưa thành công",
  RETURNED: "Đang hoàn về cửa hàng",
};
