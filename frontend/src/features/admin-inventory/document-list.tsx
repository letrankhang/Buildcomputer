"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import type { FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { Select } from "@/components/ui/select";
import { formatDateTime } from "@/lib/format";
import { usePermissions } from "@/lib/session";
import { documentsKey, getDocuments } from "./api";
import { NEW_TYPES, STATUSES, TYPES } from "./labels";

export function DocumentList() {
  const router = useRouter();
  const search = useSearchParams();
  const mayWrite = usePermissions().includes("stock:write");
  const filter = {
    type: search.get("type") ?? "",
    status: search.get("status") ?? "",
    page: Math.max(0, Number.parseInt(search.get("page") ?? "0", 10) || 0),
  };
  const documents = useQuery({
    queryKey: [...documentsKey, "list", filter],
    queryFn: () => getDocuments(filter),
    placeholderData: keepPreviousData,
  });

  function show(next: Record<string, string>) {
    const filled = Object.entries(next).filter(([, value]) => value !== "");
    router.push(`/admin/phieu-kho?${new URLSearchParams(filled)}`);
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    show({ type: String(form.get("type")), status: String(form.get("status")) });
  }

  return (
    <>
      <h1 className="text-2xl font-semibold">Phiếu kho</h1>
      {mayWrite && (
        <div className="mt-4 flex flex-wrap gap-2">
          {NEW_TYPES.map((type) => (
            <Button key={type} asChild variant="secondary">
              <Link href={`/admin/phieu-kho/moi?type=${type}`}>
                Lập {TYPES[type].toLowerCase()}
              </Link>
            </Button>
          ))}
          <Button asChild variant="secondary">
            <Link href="/admin/phieu-kho/chuyen-kho">Chuyển kho</Link>
          </Button>
        </div>
      )}
      <form
        key={search.toString()}
        method="get"
        role="search"
        onSubmit={submit}
        className="mt-6 grid items-end gap-3 sm:grid-cols-[1fr_1fr_auto]"
      >
        <Select label="Loại phiếu" name="type" defaultValue={filter.type}>
          <option value="">Tất cả</option>
          {Object.entries(TYPES).map(([value, name]) => (
            <option key={value} value={value}>
              {name}
            </option>
          ))}
        </Select>
        <Select label="Trạng thái" name="status" defaultValue={filter.status}>
          <option value="">Tất cả</option>
          {Object.entries(STATUSES).map(([value, name]) => (
            <option key={value} value={value}>
              {name}
            </option>
          ))}
        </Select>
        <Button type="submit">Lọc</Button>
      </form>
      {documents.error ? (
        <LoadError error={documents.error} retry={() => void documents.refetch()} />
      ) : !documents.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : documents.data.items.length === 0 ? (
        <p className="mt-6 text-ink-muted">Không có phiếu nào.</p>
      ) : (
        <ul className="mt-6 flex flex-col">
          {documents.data.items.map((document) => (
            <li key={document.id} className="border-b border-line py-3">
              <p className="flex flex-wrap justify-between gap-2">
                <span>
                  <Link href={`/admin/phieu-kho/${document.id}`} className="font-medium underline">
                    {document.code}
                  </Link>
                  , {TYPES[document.type].toLowerCase()}
                </span>
                <span>{STATUSES[document.status]}</span>
              </p>
              <p className="text-sm wrap-anywhere text-ink-muted">
                {document.warehouse}
                {document.toWarehouse && ` → ${document.toWarehouse}`}, {document.createdBy},{" "}
                {formatDateTime(document.createdAt)}
                {document.reason && `, ${document.reason}`}
              </p>
            </li>
          ))}
        </ul>
      )}
      {documents.data && (
        <Pagination
          page={filter.page}
          size={documents.data.size}
          total={documents.data.total}
          onChange={(page) => show({ ...filter, page: String(page) })}
        />
      )}
    </>
  );
}
