import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";
import type { Ticket, WarrantyItem, WarrantyRequest } from "@/lib/warranty";

type Schemas = components["schemas"];
export type AdminTicket = Schemas["AdminWarrantyTicket"];

export const warrantyKey = ["admin", "warranty"];
export const ticketKey = (id: number) => [...warrantyKey, "one", id];

export async function getTickets(params: { q: string; status: string; page: number }) {
  const { status, ...rest } = params;
  return (
    await http.get<Schemas["PageResponseWarrantyTicketSummary"]>("/admin/warranty-tickets", {
      params: { ...rest, ...(status && { status }) },
    })
  ).data;
}

export async function getTicket(id: number): Promise<AdminTicket> {
  return (await http.get<AdminTicket>(`/admin/warranty-tickets/${id}`)).data;
}

export async function findItems(q: string): Promise<WarrantyItem[]> {
  return (await http.get<WarrantyItem[]>("/admin/warranty-items", { params: { q } })).data;
}

export async function openTicket(request: WarrantyRequest): Promise<Ticket> {
  return (await http.post<Ticket>("/admin/warranty-tickets", request)).data;
}

export async function changeTicket(id: number, step: string, body?: unknown): Promise<void> {
  await http.post(`/admin/warranty-tickets/${id}/${step}`, body);
}
