import type { components } from "./api-types";

type Schemas = components["schemas"];
export type Invoice = Schemas["EInvoice"];
export type AdminInvoice = Schemas["AdminEInvoice"];

export const INVOICE_KINDS: Record<Invoice["kind"], string> = {
  ORIGINAL: "Hóa đơn điện tử",
  ADJUSTMENT: "Hóa đơn điều chỉnh",
};

export const INVOICE_STATUSES: Record<AdminInvoice["status"], string> = {
  PENDING: "Chờ lập",
  ISSUED: "Đã lập",
  FAILED: "Lỗi",
};

export const invoiceFileName = (number: string) => `hoa-don-${number.replace(/[^\w-]+/g, "-")}.pdf`;
