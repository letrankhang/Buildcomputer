import type { DocumentStatus, DocumentType } from "./api";

export const TYPES: Record<DocumentType, string> = {
  RECEIPT: "Phiếu nhập",
  ISSUE: "Phiếu xuất",
  STOCKTAKE: "Phiếu kiểm kê",
  RETURN: "Phiếu hàng hoàn",
  TRANSFER: "Phiếu chuyển kho",
};

export const NEW_TYPES = ["RECEIPT", "ISSUE", "STOCKTAKE"] as const;
export type NewType = (typeof NEW_TYPES)[number];

export const STATUSES: Record<DocumentStatus, string> = {
  DRAFT: "Chờ duyệt",
  APPROVED: "Đã duyệt",
  CANCELLED: "Đã hủy",
};

export const isNewType = (value: string | null): value is NewType =>
  NEW_TYPES.some((type) => type === value);
