"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import type { FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { Select } from "@/components/ui/select";
import { formatDateTime, formatMoney } from "@/lib/format";
import { ORDER_STATUSES, PAYMENT_STATUSES } from "@/lib/orders";
import { getOrders, ordersKey } from "./api";

const VIEWS = {
  ...ORDER_STATUSES,
  CANCEL_REQUESTED: "Khách xin hủy",
  REFUND_WAITING: "Chờ hoàn tiền",
};

export function OrderList() {
  const router = useRouter();
  const search = useSearchParams();
  const filter = {
    q: search.get("q") ?? "",
    view: search.get("view") ?? "",
    page: Math.max(0, Number.parseInt(search.get("page") ?? "0", 10) || 0),
  };
  const byStatus = filter.view in ORDER_STATUSES;
  const orders = useQuery({
    queryKey: [...ordersKey, "list", filter],
    queryFn: () =>
      getOrders({
        q: filter.q,
        status: byStatus ? filter.view : "",
        filter: byStatus ? "" : filter.view,
        page: filter.page,
      }),
    placeholderData: keepPreviousData,
  });

  function show(next: Record<string, string>) {
    const filled = Object.entries(next).filter(([, value]) => value !== "");
    router.push(`/admin/don-hang?${new URLSearchParams(filled)}`);
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    show({ q: String(form.get("q")).trim(), view: String(form.get("view")) });
  }

  return (
    <>
      <h1 className="text-2xl font-semibold">Đơn hàng</h1>
      <form
        key={search.toString()}
        method="get"
        role="search"
        onSubmit={submit}
        className="mt-6 grid items-end gap-3 sm:grid-cols-[2fr_1fr_auto]"
      >
        <Input
          label="Mã đơn, tên hoặc số điện thoại"
          name="q"
          maxLength={100}
          defaultValue={filter.q}
        />
        <Select label="Trạng thái" name="view" defaultValue={filter.view}>
          <option value="">Tất cả</option>
          {Object.entries(VIEWS).map(([value, name]) => (
            <option key={value} value={value}>
              {name}
            </option>
          ))}
        </Select>
        <Button type="submit">Tìm đơn</Button>
      </form>
      {orders.error ? (
        <LoadError error={orders.error} retry={() => void orders.refetch()} />
      ) : !orders.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : (
        <>
          {orders.data.items.length === 0 && (
            <p className="mt-6 text-ink-muted">Không có đơn nào.</p>
          )}
          <ul className="mt-6">
            {orders.data.items.map((order) => (
              <li key={order.code} className="border-b border-line py-3">
                <p className="flex flex-wrap justify-between gap-2">
                  <Link href={`/admin/don-hang/${order.code}`} className="font-medium underline">
                    {order.code}
                  </Link>
                  <span>
                    {ORDER_STATUSES[order.status]}, {PAYMENT_STATUSES[order.paymentStatus]}
                    {order.cancelRequested && (
                      <span className="font-medium text-danger">, khách xin hủy</span>
                    )}
                  </span>
                </p>
                <p className="flex flex-wrap justify-between gap-2 text-sm text-ink-muted">
                  <span className="min-w-0 wrap-anywhere">
                    {order.recipient}, {order.itemCount} sản phẩm, {formatDateTime(order.createdAt)}
                  </span>
                  <span>{formatMoney(order.total)}</span>
                </p>
              </li>
            ))}
          </ul>
          <Pagination
            page={filter.page}
            size={orders.data.size}
            total={orders.data.total}
            onChange={(page) => show({ q: filter.q, view: filter.view, page: String(page) })}
          />
        </>
      )}
    </>
  );
}
