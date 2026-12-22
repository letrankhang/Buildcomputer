import type { components } from "./api-types";

export const REVIEW_STATUSES: Record<components["schemas"]["AdminReview"]["status"], string> = {
  PENDING: "Chờ duyệt",
  APPROVED: "Đang hiện",
  HIDDEN: "Đã ẩn",
};
