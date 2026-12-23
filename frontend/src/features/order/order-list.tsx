"use client";

import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/empty-state";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import type { components } from "@/lib/api-types";
import { formatDateTime, formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { ORDER_STATUSES } from "@/lib/orders";

type OrderPage = components["schemas"]["PageResponseOrderSummary"];

export function OrderList() {
  const [page, setPage] = useState(0);
  const orders = useQuery({
    queryKey: ["orders", "list", page],
    queryFn: async () => (await http.get<OrderPage>("/orders", { params: { page } })).data,
    placeholderData: keepPreviousData,
  });
  if (orders.error) {
    return <LoadError error={orders.error} retry={() => void orders.refetch()} />;
  }
  if (!orders.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  if (orders.data.total === 0) {
    return (
      <EmptyState text="Bạn chưa có đơn hàng nào.">
        <Button asChild>
          <Link href="/">Xem sản phẩm</Link>
        </Button>
      </EmptyState>
    );
  }
  return (
    <>
      <ul className="max-w-3xl">
        {orders.data.items.map((order) => (
          <li key={order.code} className="border-b border-line py-4">
            <p className="flex flex-wrap justify-between gap-2">
              <Link href={`/don-hang/${order.code}`} className="font-medium underline">
                {order.code}
              </Link>
              <span>{ORDER_STATUSES[order.status]}</span>
            </p>
            <p className="mt-1 flex flex-wrap justify-between gap-2">
              <span className="min-w-0 wrap-anywhere">
                {order.firstItem}
                {order.itemCount > 1 && `, tổng ${order.itemCount} sản phẩm`}
              </span>
              <span>{formatMoney(order.total)}</span>
            </p>
            <p className="text-sm text-ink-muted">{formatDateTime(order.createdAt)}</p>
          </li>
        ))}
      </ul>
      <Pagination
        page={page}
        size={orders.data.size}
        total={orders.data.total}
        onChange={setPage}
      />
    </>
  );
}
