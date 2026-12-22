"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { Select } from "@/components/ui/select";
import { formatDateTime } from "@/lib/format";
import { ASSEMBLY_STATUSES } from "@/lib/orders";
import { getTickets, ticketsKey } from "./api";

export function TicketList() {
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(0);
  const tickets = useQuery({
    queryKey: [...ticketsKey, "list", status, page],
    queryFn: () => getTickets({ status, page }),
    placeholderData: keepPreviousData,
  });
  return (
    <>
      <h1 className="text-2xl font-semibold">Phiếu lắp ráp</h1>
      <div className="mt-6 max-w-xs">
        <Select
          label="Trạng thái"
          value={status}
          onChange={(event) => {
            setStatus(event.target.value);
            setPage(0);
          }}
        >
          <option value="">Tất cả</option>
          {Object.entries(ASSEMBLY_STATUSES).map(([value, name]) => (
            <option key={value} value={value}>
              {name}
            </option>
          ))}
        </Select>
      </div>
      {tickets.error ? (
        <LoadError error={tickets.error} retry={() => void tickets.refetch()} />
      ) : !tickets.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : (
        <>
          {tickets.data.items.length === 0 && (
            <p className="mt-6 text-ink-muted">Không có phiếu nào.</p>
          )}
          <ul className="mt-6">
            {tickets.data.items.map((ticket) => (
              <li key={ticket.orderCode} className="border-b border-line py-3">
                <p className="flex flex-wrap justify-between gap-2">
                  <Link
                    href={`/admin/don-hang/${ticket.orderCode}`}
                    className="font-medium underline"
                  >
                    {ticket.orderCode}
                  </Link>
                  <span>
                    {ASSEMBLY_STATUSES[ticket.status]}
                    {ticket.onHold && <span className="text-danger">, khách xin hủy</span>}
                  </span>
                </p>
                <p className="text-sm wrap-anywhere text-ink-muted">
                  {ticket.machines} máy, {ticket.technician ?? "chưa có người nhận"},{" "}
                  {formatDateTime(ticket.createdAt)}
                </p>
              </li>
            ))}
          </ul>
          <Pagination
            page={page}
            size={tickets.data.size}
            total={tickets.data.total}
            onChange={setPage}
          />
        </>
      )}
    </>
  );
}
