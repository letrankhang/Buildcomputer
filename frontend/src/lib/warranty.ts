import type { components } from "./api-types";

type Schemas = components["schemas"];
export type WarrantyItem = Schemas["WarrantyItem"];
export type WarrantyRequest = Schemas["WarrantyTicketRequest"];
export type Ticket = Schemas["WarrantyTicketResponse"];
export type TicketSummary = Schemas["WarrantyTicketSummary"];

export const TICKET_KINDS: Record<TicketSummary["kind"], string> = {
  WARRANTY: "Bảo hành",
  RETURN: "Đổi trả",
};

export const TICKET_STATUSES: Record<TicketSummary["status"], string> = {
  RECEIVED: "Đã tiếp nhận",
  PROCESSING: "Đang xử lý",
  DONE: "Hoàn tất",
  REJECTED: "Từ chối",
};

export const CAUSES: Record<NonNullable<WarrantyRequest["cause"]>, string> = {
  DEFECT: "Lỗi nhà sản xuất",
  WRONG_ITEM: "Giao sai hàng",
};

export const formatDay = (day: string) => day.split("-").reverse().join("/");

export function describeItem(item: WarrantyItem): string {
  return [
    item.serial ? `Serial ${item.serial}` : `Số lượng ${item.quantity}`,
    item.warrantyUntil
      ? `${item.underWarranty ? "bảo hành đến" : "hết bảo hành từ"} ${formatDay(item.warrantyUntil)}`
      : "không có bảo hành",
    item.returnable && `đổi trả đến ${formatDay(item.returnUntil)}`,
    !item.active && "đã đổi hoặc trả lại",
  ]
    .filter(Boolean)
    .join(", ");
}
