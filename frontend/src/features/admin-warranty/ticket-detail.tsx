"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { LoadError } from "@/components/ui/load-error";
import { WarrantyTicketFacts } from "@/components/warranty-ticket";
import { formatDateTime } from "@/lib/format";
import { TICKET_KINDS, TICKET_STATUSES } from "@/lib/warranty";
import { getTicket, ticketKey } from "./api";
import { TicketSteps } from "./ticket-steps";

export function WarrantyTicketDetail({ id }: { id: number }) {
  const ticket = useQuery({ queryKey: ticketKey(id), queryFn: () => getTicket(id) });
  if (ticket.error) {
    return <LoadError error={ticket.error} retry={() => void ticket.refetch()} />;
  }
  if (!ticket.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  const { customerEmail, phone, logs, earlier, goodsBack } = ticket.data;
  const { code, kind, orderCode } = ticket.data.ticket.summary;
  return (
    <div className="max-w-3xl">
      <Link href="/admin/bao-hanh" className="text-sm underline">
        Tất cả phiếu
      </Link>
      <h1 className="mt-2 text-2xl font-semibold">
        {TICKET_KINDS[kind]} {code}
      </h1>
      <p className="mt-1 wrap-anywhere">
        Khách {customerEmail}, {phone}, đơn{" "}
        <Link href={`/admin/don-hang/${orderCode}`} className="underline">
          {orderCode}
        </Link>
      </p>
      {goodsBack && <p className="mt-1">Kho đã nhận lại hàng.</p>}
      <TicketSteps data={ticket.data} />
      <WarrantyTicketFacts ticket={ticket.data.ticket} />
      <h2 className="mt-8 text-xl font-semibold">Nhật ký sửa chữa</h2>
      {logs.length === 0 && <p className="mt-2">Chưa có ghi chú.</p>}
      <ul className="mt-2">
        {logs.map(({ note, createdBy, createdAt }) => (
          <li key={createdAt} className="border-b border-line py-3">
            <p className="whitespace-pre-line wrap-anywhere">{note}</p>
            <p className="text-sm text-ink-muted wrap-anywhere">
              {createdBy}, {formatDateTime(createdAt)}
            </p>
          </li>
        ))}
      </ul>
      {earlier.length > 0 && (
        <>
          <h2 className="mt-8 text-xl font-semibold">Các phiếu trước của sản phẩm này</h2>
          <ul className="mt-2">
            {earlier.map((each) => (
              <li key={each.id} className="border-b border-line py-3">
                <Link href={`/admin/bao-hanh/${each.id}`} className="underline">
                  {TICKET_KINDS[each.kind]} {each.code}
                </Link>
                , {TICKET_STATUSES[each.status].toLowerCase()}, {formatDateTime(each.createdAt)}
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  );
}
