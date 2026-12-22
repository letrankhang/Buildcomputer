import { http } from "@/lib/http";
import type { Ticket, TicketSummary, WarrantyItem, WarrantyRequest } from "@/lib/warranty";

export const itemsKey = (order: string) => ["warranty", "items", order];
export const ticketsKey = ["warranty", "tickets"];
export const ticketKey = (id: number) => [...ticketsKey, id];

export async function getItems(order: string): Promise<WarrantyItem[]> {
  return (await http.get<WarrantyItem[]>("/warranty-items", { params: { order } })).data;
}

export async function getTickets(): Promise<TicketSummary[]> {
  return (await http.get<TicketSummary[]>("/warranty-tickets")).data;
}

export async function getTicket(id: number): Promise<Ticket> {
  return (await http.get<Ticket>(`/warranty-tickets/${id}`)).data;
}

export async function openTicket(request: WarrantyRequest): Promise<Ticket> {
  return (await http.post<Ticket>("/warranty-tickets", request)).data;
}

export async function addPhoto(id: number, file: File): Promise<void> {
  const body = new FormData();
  body.set("file", file);
  await http.post(`/warranty-tickets/${id}/photos`, body, { timeout: 60_000 });
}
