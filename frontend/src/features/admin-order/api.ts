import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type AdminOrder = Schemas["AdminOrderResponse"];
export type ShipRequest = Schemas["ShipRequest"];

export const ordersKey = ["admin", "orders"];
export const adminOrderKey = (code: string) => [...ordersKey, "one", code];

export async function getOrders(params: Record<string, string | number>) {
  const filled = Object.fromEntries(Object.entries(params).filter(([, value]) => value !== ""));
  return (await http.get<Schemas["PageResponseOrderSummary"]>("/admin/orders", { params: filled }))
    .data;
}

export async function getOrder(code: string): Promise<AdminOrder> {
  return (await http.get<AdminOrder>(`/admin/orders/${code}`)).data;
}

export async function changeOrder(code: string, step: string, body?: unknown): Promise<AdminOrder> {
  return (await http.post<AdminOrder>(`/admin/orders/${code}/${step}`, body)).data;
}

export async function getReceipt(code: string): Promise<Blob> {
  const { data } = await http.get<Blob>(`/admin/orders/${code}/receipt.pdf`, {
    responseType: "blob",
  });
  return data;
}
