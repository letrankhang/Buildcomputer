import type { DocumentStatus, DocumentType } from "./api";

export const TYPES: Record<DocumentType, string> = {
  RECEIPT: "Phiếu nhập",
  ISSUE: "Phiếu xuất",
  STOCKTAKE: "Phiếu kiểm kê",
};

export const STATUSES: Record<DocumentStatus, string> = {
  DRAFT: "Chờ duyệt",
  APPROVED: "Đã duyệt",
  CANCELLED: "Đã hủy",
};

export const isType = (value: string | null): value is DocumentType =>
  value !== null && value in TYPES;
