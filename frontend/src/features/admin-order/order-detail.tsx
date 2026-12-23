"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Journey } from "@/components/journey";
import { LoadError } from "@/components/ui/load-error";
import { formatDateTime, formatMoney } from "@/lib/format";
import { ORDER_STATUSES, PAYMENT_METHODS, PAYMENT_STATUSES } from "@/lib/orders";
import { PROVINCES } from "@/lib/provinces";
import { type AdminOrder, adminOrderKey, getOrder } from "./api";
import { AssemblyTicket } from "./assembly-ticket";
import { OrderActions } from "./order-actions";
import { ParcelPanel } from "./parcel-panel";
import { WarehousePanel } from "./warehouse-panel";

const ONLINE_OUTCOMES: Record<AdminOrder["onlinePayments"][number]["outcome"], string> = {
  ACCEPTED: "đã ghi nhận",
  FAILED: "không thành công",
  WRONG_AMOUNT: "sai số tiền, cần kiểm tra và hoàn lại",
  EXTRA: "trả thừa, cần hoàn lại",
  UNKNOWN_ORDER: "không rõ đơn",
};

function isWaitingForCarrier(data?: AdminOrder): boolean {
  const shipment = data?.order.shipment;
  return data?.order.status === "SHIPPING" && !!shipment && !shipment.trackingCode;
}

export function OrderDetail({ code }: { code: string }) {
  const order = useQuery({
    queryKey: adminOrderKey(code),
    queryFn: () => getOrder(code),
    refetchInterval: ({ state }) => (isWaitingForCarrier(state.data) ? 3_000 : false),
  });
  if (order.error) {
    return <LoadError error={order.error} retry={() => void order.refetch()} />;
  }
  if (!order.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  return (
    <>
      <Link href="/admin/don-hang" className="text-sm underline">
        Tất cả đơn hàng
      </Link>
      <h1 className="mt-2 text-2xl font-semibold">Đơn {code}</h1>
      <p className="mt-1">
        {ORDER_STATUSES[order.data.order.status]},{" "}
        {PAYMENT_STATUSES[order.data.order.paymentStatus]}
      </p>
      <OrderActions data={order.data} />
      <WarehousePanel data={order.data} />
      <ParcelPanel data={order.data} />
      {order.data.order.assembly && <AssemblyTicket code={code} />}
      <Content data={order.data} />
    </>
  );
}

function Content({ data }: { data: AdminOrder }) {
  const { order, payment, refunds } = data;
  const { shipTo, invoice, shipment } = order;
  const facts = [
    ["Khách", `${shipTo.recipient}, ${shipTo.phone}, ${data.customerEmail}`],
    ["Địa chỉ", `${shipTo.street}, ${shipTo.ward}, ${PROVINCES[shipTo.province]}`],
    ["Thanh toán", PAYMENT_METHODS[order.paymentMethod]],
    [
      "Đã nhận tiền",
      payment && [payment.by, formatDateTime(payment.at), payment.note].filter(Boolean).join(", "),
    ],
    [
      "Hoàn tiền",
      refunds
        .map(({ amount, approval }) =>
          approval
            ? `${formatMoney(amount)}, ${approval.by}, ${formatDateTime(approval.at)}`
            : `${formatMoney(amount)}, chờ duyệt`,
        )
        .join("; "),
    ],
    [
      "Vận chuyển",
      shipment && [shipment.carrier, shipment.trackingCode].filter(Boolean).join(", "),
    ],
    ["Ghi chú của khách", order.note],
    [
      "Hóa đơn",
      invoice && `${invoice.name}, ${invoice.taxCode}, ${invoice.address}, ${invoice.email}`,
    ],
  ].filter(([, value]) => value);
  return (
    <>
      <dl className="mt-6 grid gap-x-6 gap-y-2 sm:grid-cols-[auto_1fr]">
        {facts.map(([name, value]) => (
          <div key={name} className="contents">
            <dt className="text-sm text-ink-muted">{name}</dt>
            <dd className="wrap-anywhere">{value}</dd>
          </div>
        ))}
      </dl>
      <h2 className="mt-8 text-xl font-semibold">Sản phẩm</h2>
      <ul className="mt-2">
        {order.lines.map((line) => (
          <li key={line.variantId} className="flex justify-between gap-4 border-b border-line py-3">
            <span className="min-w-0 wrap-anywhere">
              <span className="font-medium">{line.sku}</span> {line.name} x {line.quantity}
            </span>
            <span>{formatMoney(line.unitPrice * line.quantity)}</span>
          </li>
        ))}
      </ul>
      <p className="mt-3 text-right">
        {order.discounts.map(({ name, amount }) => (
          <span key={name} className="block wrap-anywhere">
            {name}: {formatMoney(-amount)}
          </span>
        ))}
        Phí giao {formatMoney(order.shippingFee)},{" "}
        {order.assemblyFee > 0 && `phí lắp ráp ${formatMoney(order.assemblyFee)}, `}tổng{" "}
        <span className="font-semibold">{formatMoney(order.total)}</span>
      </p>
      {data.onlinePayments.length > 0 && (
        <>
          <h2 className="mt-8 text-xl font-semibold">Giao dịch online</h2>
          <ul className="mt-2">
            {data.onlinePayments.map(({ provider, transactionId, amount, outcome, receivedAt }) => (
              <li key={`${provider}-${transactionId}`} className="wrap-anywhere">
                {formatMoney(amount)}, {ONLINE_OUTCOMES[outcome]}
                <span className="block text-sm text-ink-muted">
                  {provider}, {transactionId}, {formatDateTime(receivedAt)}
                </span>
              </li>
            ))}
          </ul>
        </>
      )}
      {data.goods.some(({ serials }) => serials.length > 0) && (
        <>
          <h2 className="mt-8 text-xl font-semibold">Serial đã xuất</h2>
          <ul className="mt-2">
            {data.goods
              .filter(({ serials }) => serials.length > 0)
              .map(({ variantId, name, serials }) => (
                <li key={variantId} className="wrap-anywhere">
                  {name}: {serials.join(", ")}
                </li>
              ))}
          </ul>
        </>
      )}
      {shipment && <Journey steps={shipment.journey} />}
      <h2 className="mt-8 text-xl font-semibold">Quá trình xử lý</h2>
      <ol className="mt-2 flex flex-col gap-2">
        {data.history.map(({ status, note, changedAt, changedBy }) => (
          <li key={`${status}-${changedAt}`} className="wrap-anywhere">
            <span className="font-medium">{ORDER_STATUSES[status]}</span>
            <span className="text-sm text-ink-muted">
              , {changedBy ?? "hệ thống"}, {formatDateTime(changedAt)}
              {note && `, ${note}`}
            </span>
          </li>
        ))}
      </ol>
    </>
  );
}
