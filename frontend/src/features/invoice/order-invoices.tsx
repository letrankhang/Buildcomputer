"use client";

import { useQuery } from "@tanstack/react-query";
import { DownloadButton } from "@/components/download-button";
import { LoadError } from "@/components/ui/load-error";
import { formatDateTime, formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { INVOICE_KINDS, type Invoice, invoiceFileName } from "@/lib/invoices";

async function getInvoices(order: string): Promise<Invoice[]> {
  return (await http.get<Invoice[]>("/e-invoices", { params: { order } })).data;
}

async function getFile(id: number): Promise<Blob> {
  return (await http.get<Blob>(`/e-invoices/${id}/file`, { responseType: "blob" })).data;
}

export function OrderInvoices({ code }: { code: string }) {
  const invoices = useQuery({
    queryKey: ["invoices", code],
    queryFn: () => getInvoices(code),
  });
  if (invoices.error) {
    return <LoadError error={invoices.error} retry={() => void invoices.refetch()} />;
  }
  if (!invoices.data?.length) {
    return null;
  }
  return (
    <section aria-labelledby="hoa-don" className="mt-8 max-w-3xl">
      <h2 id="hoa-don" className="text-xl font-semibold">
        Hóa đơn điện tử
      </h2>
      <ul className="mt-2">
        {invoices.data.map(({ id, kind, number, amount, issuedAt }) => (
          <li key={id} className="border-b border-line py-3">
            <p className="wrap-anywhere">
              {INVOICE_KINDS[kind]} số {number}
            </p>
            <p className="mb-2 text-sm text-ink-muted">
              {formatMoney(amount)}, {formatDateTime(issuedAt)}
            </p>
            <DownloadButton
              size="sm"
              label="Tải hóa đơn"
              fileName={invoiceFileName(number)}
              getFile={() => getFile(id)}
            />
          </li>
        ))}
      </ul>
    </section>
  );
}
