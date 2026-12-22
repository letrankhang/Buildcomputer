"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { type FormEvent, useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { Select } from "@/components/ui/select";
import { formatDateTime } from "@/lib/format";
import { TICKET_KINDS, TICKET_STATUSES } from "@/lib/warranty";
import { getTickets, warrantyKey } from "./api";
import { ItemLookup } from "./item-lookup";

export function WarrantyTickets() {
  const [search, setSearch] = useState({ q: "", status: "", page: 0 });
  const tickets = useQuery({
    queryKey: [...warrantyKey, "list", search],
    queryFn: () => getTickets(search),
    placeholderData: keepPreviousData,
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setSearch({ q: String(form.get("q")).trim(), status: String(form.get("status")), page: 0 });
  }

  return (
    <>
      <h1 className="text-2xl font-semibold">Bảo hành, đổi trả</h1>
      <form
        method="get"
        onSubmit={submit}
        className="mt-6 grid max-w-3xl items-end gap-3 sm:grid-cols-[1fr_12rem_auto]"
      >
        <Input label="Serial, mã đơn hoặc số điện thoại" name="q" maxLength={100} />
        <Select label="Trạng thái" name="status">
          <option value="">Tất cả</option>
          {Object.entries(TICKET_STATUSES).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </Select>
        <Button type="submit">Tìm</Button>
      </form>
      {search.q && <ItemLookup text={search.q} />}
      <section aria-label="Danh sách phiếu" className="mt-8 max-w-3xl">
        <h2 className="text-xl font-semibold">Phiếu</h2>
        {tickets.error && <LoadError error={tickets.error} retry={() => void tickets.refetch()} />}
        {tickets.data?.total === 0 && <p className="mt-3">Không có phiếu nào.</p>}
        <ul className="mt-2">
          {tickets.data?.items.map(({ id, code, kind, status, name, serial, createdAt }) => (
            <li key={id} className="border-b border-line py-3">
              <p className="flex flex-wrap justify-between gap-2">
                <Link href={`/admin/bao-hanh/${id}`} className="font-medium underline">
                  {TICKET_KINDS[kind]} {code}
                </Link>
                <span>{TICKET_STATUSES[status]}</span>
              </p>
              <p className="wrap-anywhere">
                {name}
                {serial && `, serial ${serial}`}
              </p>
              <p className="text-sm text-ink-muted">{formatDateTime(createdAt)}</p>
            </li>
          ))}
        </ul>
        {tickets.data && tickets.data.total > 0 && (
          <Pagination
            page={search.page}
            size={tickets.data.size}
            total={tickets.data.total}
            onChange={(page) => setSearch({ ...search, page })}
          />
        )}
      </section>
    </>
  );
}
