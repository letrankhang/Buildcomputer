import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type AdminOrder = Schemas["AdminOrderResponse"];
export type ShipRequest = Schemas["ShipRequest"];

export const ordersKey = ["admin", "orders"];
export const adminOrderKey = (code: string) => [...ordersKey, "one", code];

export const carriersKey = ["admin", "carriers"];

export async function getCarriers() {
  return (await http.get<Schemas["CarrierInfo"][]>("/admin/carriers")).data;
}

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

export type Ticket = Schemas["TicketResponse"];

export const ticketsKey = ["admin", "assembly"];
export const ticketKey = (code: string) => [...ticketsKey, "one", code];

export async function getTickets(params: Record<string, string | number>) {
  const filled = Object.fromEntries(Object.entries(params).filter(([, value]) => value !== ""));
  return (
    await http.get<Schemas["PageResponseTicketSummary"]>("/admin/assembly-tickets", {
      params: filled,
    })
  ).data;
}

export async function getTicket(code: string): Promise<Ticket> {
  return (await http.get<Ticket>(`/admin/assembly-tickets/${code}`)).data;
}

export async function changeTicket(code: string, step: string, body?: unknown): Promise<Ticket> {
  return (await http.post<Ticket>(`/admin/assembly-tickets/${code}/${step}`, body)).data;
}

export async function getReceipt(code: string): Promise<Blob> {
  const { data } = await http.get<Blob>(`/admin/orders/${code}/receipt.pdf`, {
    responseType: "blob",
  });
  return data;
}
