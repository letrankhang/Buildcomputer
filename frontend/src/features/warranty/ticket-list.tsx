"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { LoadError } from "@/components/ui/load-error";
import { formatDateTime } from "@/lib/format";
import { TICKET_KINDS, TICKET_STATUSES } from "@/lib/warranty";
import { getTickets, ticketsKey } from "./api";

export function TicketList() {
  const tickets = useQuery({ queryKey: ticketsKey, queryFn: getTickets });
  if (tickets.error) {
    return <LoadError error={tickets.error} retry={() => void tickets.refetch()} />;
  }
  if (!tickets.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  return (
    <>
      <p>
        Để gửi yêu cầu mới, mở{" "}
        <Link href="/don-hang" className="underline">
          đơn hàng đã hoàn thành
        </Link>{" "}
        rồi chọn sản phẩm.
      </p>
      {tickets.data.length === 0 && <p className="mt-4">Bạn chưa có phiếu nào.</p>}
      <ul className="mt-4 max-w-3xl">
        {tickets.data.map(({ id, code, kind, status, name, createdAt }) => (
          <li key={id} className="border-b border-line py-4">
            <p className="flex flex-wrap justify-between gap-2">
              <Link href={`/bao-hanh/${id}`} className="font-medium underline">
                {TICKET_KINDS[kind]} {code}
              </Link>
              <span>{TICKET_STATUSES[status]}</span>
            </p>
            <p className="mt-1 wrap-anywhere">{name}</p>
            <p className="text-sm text-ink-muted">{formatDateTime(createdAt)}</p>
          </li>
        ))}
      </ul>
    </>
  );
}
