"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { Journey } from "@/components/journey";
import { LoadError } from "@/components/ui/load-error";
import { ReasonAction } from "@/components/ui/reason-action";
import { formatDateTime, formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import {
  ASSEMBLY_STATUSES,
  getOrder,
  type Order,
  ORDER_STATUSES,
  orderKey,
  PAYMENT_METHODS,
  PAYMENT_STATUSES,
} from "@/lib/orders";
import { PROVINCES } from "@/lib/provinces";
import { PayOnline } from "./pay-online";

export function OrderView({ code }: { code: string }) {
  const order = useQuery({ queryKey: orderKey(code), queryFn: () => getOrder(code) });
  if (order.error) {
    return <LoadError error={order.error} retry={() => void order.refetch()} />;
  }
  if (!order.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  return <OrderContent order={order.data} />;
}

function OrderContent({ order }: { order: Order }) {
  const { shipTo, invoice, transfer } = order;
  return (
    <div className="max-w-3xl">
      <Link href="/don-hang" className="text-sm underline">
        Tất cả đơn hàng
      </Link>
      <h1 className="mt-2 display text-3xl sm:text-5xl wrap-anywhere">Đơn hàng {order.code}</h1>
      <p className="mt-2 text-ink-muted">Đặt lúc {formatDateTime(order.createdAt)}</p>
      <p className="mt-2 font-medium">{ORDER_STATUSES[order.status]}</p>
      {order.assembly && order.status === "PROCESSING" && (
        <p className="mt-1">Lắp ráp: {ASSEMBLY_STATUSES[order.assembly].toLowerCase()}</p>
      )}
      {order.shipment && (
        <p className="mt-1 wrap-anywhere">
          {order.shipment.carrier},{" "}
          {order.shipment.trackingCode
            ? `mã vận đơn ${order.shipment.trackingCode}`
            : "đang chờ mã vận đơn"}
        </p>
      )}
      <CancelOrder order={order} />

      {order.payBefore && <PayOnline order={order} payBefore={order.payBefore} />}

      {transfer && (
        <section className="mt-6 rounded-panel border border-primary p-5 sm:p-7">
          <h2 className="text-xl font-semibold">Chuyển khoản để hoàn tất</h2>
          <p className="mt-1">
            Vui lòng chuyển trước {formatDateTime(transfer.deadline)}. Sau thời gian này đơn tự hủy.
          </p>
          <dl className="mt-3 grid grid-cols-[auto_1fr] gap-x-6 gap-y-1">
            <Fact name="Ngân hàng" value={transfer.bank} />
            <Fact name="Số tài khoản" value={transfer.account} />
            <Fact name="Chủ tài khoản" value={transfer.owner} />
            <Fact name="Số tiền" value={formatMoney(transfer.amount)} />
            <Fact name="Nội dung" value={transfer.content} />
          </dl>
        </section>
      )}

      <section className="mt-8">
        <h2 className="text-xl font-semibold">Sản phẩm</h2>
        <ul className="mt-2">
          {order.lines.map((line) => (
            <li
              key={line.variantId}
              className="flex justify-between gap-4 border-b border-line py-3"
            >
              <span className="min-w-0 wrap-anywhere">
                {line.name} x {line.quantity}
                {line.warrantyMonths > 0 && (
                  <span className="block text-sm text-ink-muted">
                    Bảo hành {line.warrantyMonths} tháng
                  </span>
                )}
              </span>
              <span>{formatMoney(line.unitPrice * line.quantity)}</span>
            </li>
          ))}
        </ul>
        <dl className="mt-3 ml-auto grid w-fit grid-cols-[auto_auto] gap-x-8 gap-y-1 text-right">
          <Fact name="Tiền hàng" value={formatMoney(order.subtotal)} />
          {order.discounts.map(({ name, amount }) => (
            <Fact key={name} name={name} value={formatMoney(-amount)} />
          ))}
          <Fact name="Phí giao hàng" value={formatMoney(order.shippingFee)} />
          {order.assemblyFee > 0 && (
            <Fact name="Phí lắp ráp" value={formatMoney(order.assemblyFee)} />
          )}
          <Fact name="Tổng cộng" value={formatMoney(order.total)} />
        </dl>
      </section>

      <section className="mt-8">
        <h2 className="text-xl font-semibold">Giao hàng và thanh toán</h2>
        <dl className="mt-3 grid gap-x-6 gap-y-1 sm:grid-cols-[auto_1fr]">
          <Fact name="Người nhận" value={`${shipTo.recipient}, ${shipTo.phone}`} />
          <Fact
            name="Địa chỉ"
            value={`${shipTo.street}, ${shipTo.ward}, ${PROVINCES[shipTo.province]}`}
          />
          <Fact
            name="Thanh toán"
            value={`${PAYMENT_METHODS[order.paymentMethod]}, ${PAYMENT_STATUSES[order.paymentStatus]}`}
          />
          {order.note && <Fact name="Ghi chú" value={order.note} />}
          {invoice && (
            <Fact
              name="Hóa đơn"
              value={`${invoice.name}, mã số thuế ${invoice.taxCode}, ${invoice.address}, ${invoice.email}`}
            />
          )}
        </dl>
      </section>

      {order.shipment && <Journey steps={order.shipment.journey} />}

      <section className="mt-8">
        <h2 className="text-xl font-semibold">Quá trình xử lý</h2>
        <ol className="mt-3 flex flex-col gap-2">
          {order.history.map(({ status, note, changedAt }) => (
            <li key={`${status}-${changedAt}`} className="wrap-anywhere">
              <span className="font-medium">{ORDER_STATUSES[status]}</span>,{" "}
              {formatDateTime(changedAt)}
              {note && <span className="block text-ink-muted">Lý do: {note}</span>}
            </li>
          ))}
        </ol>
      </section>
    </div>
  );
}

function CancelOrder({ order }: { order: Order }) {
  const queryClient = useQueryClient();
  if (order.cancelRequested) {
    return <p className="mt-3">Cửa hàng đã nhận yêu cầu hủy và sẽ trả lời bạn.</p>;
  }
  const direct = order.status === "PENDING";
  if (!direct && order.status !== "PROCESSING") {
    return null;
  }
  return (
    <div className="mt-3">
      <ReasonAction
        trigger={{ variant: "secondary", children: direct ? "Hủy đơn" : "Xin hủy đơn" }}
        title={direct ? "Hủy đơn này?" : "Xin hủy đơn này?"}
        description={
          direct
            ? "Đơn sẽ hủy ngay và không khôi phục được."
            : `Cửa hàng đang chuẩn bị hàng nên cần đồng ý trước khi hủy.${
                order.assemblyFee > 0 ? " Phí lắp ráp không được hoàn khi máy đã bắt đầu lắp." : ""
              }`
        }
        confirm={direct ? "Đồng ý hủy" : "Gửi yêu cầu"}
        danger
        onConfirm={async (reason) => {
          try {
            const changed = await http.post<Order>(`/orders/${order.code}/cancel`, { reason });
            queryClient.setQueryData(orderKey(order.code), changed.data);
          } finally {
            void queryClient.invalidateQueries({ queryKey: ["orders"] });
          }
        }}
      />
    </div>
  );
}

function Fact({ name, value }: { name: string; value: string }) {
  return (
    <>
      <dt className="text-ink-muted">{name}</dt>
      <dd className="min-w-0 wrap-anywhere">{value}</dd>
    </>
  );
}
