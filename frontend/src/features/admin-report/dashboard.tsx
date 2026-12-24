"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { LoadError } from "@/components/ui/load-error";
import type { components } from "@/lib/api-types";
import { formatDateTime, formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { ORDER_STATUSES } from "@/lib/orders";
import { usePermissions } from "@/lib/session";
import { Revenue } from "./revenue";

type Numbers = components["schemas"]["Dashboard"];

export function Dashboard() {
  const allowed = usePermissions().includes("report:view");
  return (
    <>
      <h1 className="text-2xl font-semibold">Tổng quan</h1>
      {allowed ? (
        <>
          <Today />
          <Revenue />
        </>
      ) : (
        <p className="mt-2 text-ink-muted">Chọn một mục trong menu để bắt đầu.</p>
      )}
    </>
  );
}

function Today() {
  const numbers = useQuery({
    queryKey: ["admin", "dashboard"],
    queryFn: async () => (await http.get<Numbers>("/admin/dashboard")).data,
  });
  if (numbers.error) {
    return <LoadError error={numbers.error} retry={() => void numbers.refetch()} />;
  }
  if (!numbers.data) {
    return <p className="mt-4 text-ink-muted">Đang tải…</p>;
  }
  const { queues, latestOrders, lowStock, failedInvoices, newContacts, waitingChats } =
    numbers.data;
  const facts = [
    ["Doanh thu hôm nay", formatMoney(numbers.data.revenueToday)],
    ["Doanh thu tháng này", formatMoney(numbers.data.revenueThisMonth)],
    ["Đơn đặt hôm nay", String(numbers.data.ordersToday)],
  ];
  const work = [
    ["đơn chờ xác nhận", queues.toConfirm, "/admin/don-hang?view=PENDING"],
    ["đơn chờ xuất kho", queues.toShip, "/admin/don-hang?view=PROCESSING"],
    ["khách xin hủy đơn", queues.cancelRequests, "/admin/don-hang?view=CANCEL_REQUESTED"],
    ["khoản chờ hoàn tiền", queues.refunds, "/admin/don-hang?view=REFUND_WAITING"],
    ["khách chờ trả lời chat", waitingChats, "/admin/chat"],
    ["liên hệ của khách chưa xử lý", newContacts, "/admin/lien-he"],
    ["hóa đơn điện tử bị lỗi", failedInvoices, "/admin/hoa-don?status=FAILED"],
    ["sản phẩm sắp hết hàng", lowStock, "/admin/kho?low=true"],
  ] as const;
  return (
    <>
      <dl className="mt-6 grid gap-3 sm:grid-cols-3">
        {facts.map(([name, value]) => (
          <div key={name} className="rounded-panel bg-surface-muted p-5 sm:p-7">
            <dt className="text-sm text-ink-muted">{name}</dt>
            <dd className="mt-1 text-2xl font-semibold wrap-anywhere">{value}</dd>
          </div>
        ))}
      </dl>
      <div className="mt-8 grid gap-8 lg:grid-cols-2">
        <section aria-labelledby="can-lam">
          <h2 id="can-lam" className="text-xl font-semibold">
            Việc cần làm
          </h2>
          <ul className="mt-2">
            {work.map(([name, count, href]) => (
              <li key={name} className="border-b border-line py-2">
                <Link href={href} className="underline">
                  {count} {name}
                </Link>
              </li>
            ))}
          </ul>
        </section>
        <section aria-labelledby="don-moi">
          <h2 id="don-moi" className="text-xl font-semibold">
            Đơn mới nhất
          </h2>
          {latestOrders.length === 0 && <p className="mt-2 text-ink-muted">Chưa có đơn nào.</p>}
          <ul className="mt-2">
            {latestOrders.map((order) => (
              <li key={order.code} className="border-b border-line py-2">
                <p className="flex flex-wrap justify-between gap-2">
                  <Link href={`/admin/don-hang/${order.code}`} className="underline">
                    {order.code}
                  </Link>
                  <span>{formatMoney(order.total)}</span>
                </p>
                <p className="text-sm text-ink-muted">
                  {ORDER_STATUSES[order.status]}, {formatDateTime(order.createdAt)}
                </p>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </>
  );
}
