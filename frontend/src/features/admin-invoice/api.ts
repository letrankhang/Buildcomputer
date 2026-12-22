import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type InvoiceList = components["schemas"]["EInvoiceList"];

export const invoicesKey = ["admin", "invoices"];

export async function getInvoices(params: {
  q: string;
  status: string;
  page: number;
}): Promise<InvoiceList> {
  const { status, ...rest } = params;
  return (
    await http.get<InvoiceList>("/admin/e-invoices", {
      params: { ...rest, ...(status && { status }) },
    })
  ).data;
}

export async function retryInvoice(id: number): Promise<void> {
  await http.post(`/admin/e-invoices/${id}/retry`);
}

export async function getInvoiceFile(id: number): Promise<Blob> {
  return (await http.get<Blob>(`/admin/e-invoices/${id}/file`, { responseType: "blob" })).data;
}
