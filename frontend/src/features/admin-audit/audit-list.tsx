"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useRouter, useSearchParams } from "next/navigation";
import type { FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { Select } from "@/components/ui/select";
import { formatDateTime } from "@/lib/format";
import { type AuditEntry, type AuditFilter, getAuditLog } from "./api";
import { ACTIONS, FIELDS, showValue } from "./labels";

export function AuditList() {
  const router = useRouter();
  const search = useSearchParams();
  const filter: AuditFilter = {
    actor: search.get("actor") ?? "",
    action: search.get("action") ?? "",
    from: search.get("from") ?? "",
    to: search.get("to") ?? "",
    page: Math.max(0, Number.parseInt(search.get("page") ?? "0", 10) || 0),
  };
  const log = useQuery({
    queryKey: ["admin", "audit", filter],
    queryFn: () => getAuditLog(filter),
    placeholderData: keepPreviousData,
  });

  function show(next: Record<string, string>) {
    const filled = Object.entries(next).filter(([, value]) => value !== "");
    router.push(`/admin/nhat-ky?${new URLSearchParams(filled)}`);
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    show(
      Object.fromEntries(
        ["actor", "action", "from", "to"].map((name) => [name, String(form.get(name)).trim()]),
      ),
    );
  }

  return (
    <>
      <h1 className="text-2xl font-semibold">Nhật ký</h1>
      <form
        key={search.toString()}
        method="get"
        role="search"
        onSubmit={submit}
        className="mt-6 grid items-end gap-3 sm:grid-cols-2 xl:grid-cols-[2fr_1.5fr_1fr_1fr_auto]"
      >
        <Input label="Email người làm" name="actor" maxLength={100} defaultValue={filter.actor} />
        <Select label="Hành động" name="action" defaultValue={filter.action}>
          <option value="">Tất cả</option>
          {Object.entries(ACTIONS).map(([code, name]) => (
            <option key={code} value={code}>
              {name}
            </option>
          ))}
        </Select>
        <Input label="Từ ngày" name="from" type="date" defaultValue={filter.from} />
        <Input label="Đến ngày" name="to" type="date" defaultValue={filter.to} />
        <Button type="submit">Lọc</Button>
      </form>

      {log.error ? (
        <LoadError error={log.error} retry={() => void log.refetch()} />
      ) : !log.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : (
        <>
          {log.data.items.length === 0 ? (
            <p className="mt-6 text-ink-muted">Không có mục nào phù hợp.</p>
          ) : (
            <ul className="mt-6 flex flex-col gap-3">
              {log.data.items.map((entry) => (
                <Entry key={entry.id} entry={entry} />
              ))}
            </ul>
          )}
          <Pagination
            page={filter.page}
            size={log.data.size}
            total={log.data.total}
            onChange={(page) => show({ ...filter, page: String(page) })}
          />
        </>
      )}
    </>
  );
}

function Entry({ entry }: { entry: AuditEntry }) {
  return (
    <li className="rounded-panel bg-surface-muted p-5 sm:p-7 wrap-anywhere">
      <p className="font-medium">
        {ACTIONS[entry.action] ?? entry.action}: {entry.targetLabel}
      </p>
      <p className="mt-1 text-sm text-ink-muted">
        <time dateTime={entry.createdAt}>{formatDateTime(entry.createdAt)}</time>,{" "}
        {entry.actorEmail}, IP {entry.ip}
      </p>
      {entry.changes.length > 0 && (
        <ul className="mt-2 text-sm">
          {entry.changes.map(({ field, before, after }) => (
            <li key={field}>
              {FIELDS[field] ?? field}: {showValue(before)} → {showValue(after)}
            </li>
          ))}
        </ul>
      )}
    </li>
  );
}
