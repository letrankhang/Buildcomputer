"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import type { FormEvent } from "react";
import { DownloadButton } from "@/components/download-button";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { Select } from "@/components/ui/select";
import { formatDateTime, formatMoney } from "@/lib/format";
import {
  type AdminInvoice,
  INVOICE_KINDS,
  INVOICE_STATUSES,
  invoiceFileName,
} from "@/lib/invoices";
import { getInvoiceFile, getInvoices, invoicesKey } from "./api";
import { RetryInvoice } from "./retry-invoice";

export function InvoiceList() {
  const router = useRouter();
  const search = useSearchParams();
  const wanted = search.get("status") ?? "";
  const filter = {
    q: search.get("q") ?? "",
    status: wanted in INVOICE_STATUSES ? wanted : "",
    page: Math.max(0, Number.parseInt(search.get("page") ?? "0", 10) || 0),
  };
  const invoices = useQuery({
    queryKey: [...invoicesKey, filter],
    queryFn: () => getInvoices(filter),
    placeholderData: keepPreviousData,
  });

  function show(next: Record<string, string>) {
    const filled = Object.entries(next).filter(([, value]) => value !== "");
    router.push(`/admin/hoa-don?${new URLSearchParams(filled)}`);
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    show({ q: String(form.get("q")).trim(), status: String(form.get("status")) });
  }

  return (
    <>
      <h1 className="text-2xl font-semibold">Hóa đơn điện tử</h1>
      <form
        key={search.toString()}
        method="get"
        role="search"
        onSubmit={submit}
        className="mt-6 grid items-end gap-3 sm:grid-cols-[2fr_1fr_auto]"
      >
        <Input label="Mã đơn hoặc số hóa đơn" name="q" maxLength={100} defaultValue={filter.q} />
        <Select label="Trạng thái" name="status" defaultValue={filter.status}>
          <option value="">Tất cả</option>
          {Object.entries(INVOICE_STATUSES).map(([value, name]) => (
            <option key={value} value={value}>
              {name}
            </option>
          ))}
        </Select>
        <Button type="submit">Tìm hóa đơn</Button>
      </form>
      {invoices.error ? (
        <LoadError error={invoices.error} retry={() => void invoices.refetch()} />
      ) : !invoices.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : (
        <>
          {!invoices.data.connected && (
            <p className="mt-6">
              Cửa hàng chưa kết nối nhà cung cấp hóa đơn điện tử. Hóa đơn được giữ ở trạng thái chờ
              lập, hãy lập trên phần mềm của kế toán.
            </p>
          )}
          {invoices.data.page.items.length === 0 && (
            <p className="mt-6 text-ink-muted">Không có hóa đơn nào.</p>
          )}
          <ul className="mt-6">
            {invoices.data.page.items.map((invoice) => (
              <InvoiceRow key={invoice.id} invoice={invoice} connected={invoices.data.connected} />
            ))}
          </ul>
          <Pagination
            page={filter.page}
            size={invoices.data.page.size}
            total={invoices.data.page.total}
            onChange={(page) => show({ q: filter.q, status: filter.status, page: String(page) })}
          />
        </>
      )}
    </>
  );
}

function InvoiceRow({ invoice, connected }: { invoice: AdminInvoice; connected: boolean }) {
  const { id, kind, status, orderCode, amount, number, issuedAt, createdAt, error } = invoice;
  return (
    <li className="border-b border-line py-3">
      <p className="flex flex-wrap justify-between gap-2">
        <span className="min-w-0 wrap-anywhere">
          {INVOICE_KINDS[kind]} {number && `số ${number}`} của đơn{" "}
          <Link href={`/admin/don-hang/${orderCode}`} className="underline">
            {orderCode}
          </Link>
        </span>
        <span className={status === "FAILED" ? "font-medium text-danger" : undefined}>
          {INVOICE_STATUSES[status]}
        </span>
      </p>
      <p className="text-sm text-ink-muted">
        {formatMoney(amount)}, {formatDateTime(issuedAt ?? createdAt)}
      </p>
      {error && <p className="mt-1 wrap-anywhere">{error}</p>}
      <div className="mt-2 empty:hidden">
        {number && (
          <DownloadButton
            size="sm"
            label="Tải hóa đơn"
            fileName={invoiceFileName(number)}
            getFile={() => getInvoiceFile(id)}
          />
        )}
        {!number && connected && <RetryInvoice id={id} />}
      </div>
    </li>
  );
}
