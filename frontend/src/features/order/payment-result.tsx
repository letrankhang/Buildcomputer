"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { LoadError } from "@/components/ui/load-error";
import { formatMoney } from "@/lib/format";
import { getOrder, type Order, orderKey } from "@/lib/orders";
import { PayOnline } from "./pay-online";

const CHECK_EVERY_MS = 3000;

export function PaymentResult({ code }: { code: string }) {
  const order = useQuery({
    queryKey: orderKey(code),
    queryFn: () => getOrder(code),
    staleTime: 0,
    refetchInterval: ({ state }) => (state.data?.payBefore ? CHECK_EVERY_MS : false),
  });
  if (!order.data) {
    return order.error ? (
      <LoadError error={order.error} retry={() => void order.refetch()} />
    ) : (
      <p className="text-ink-muted">Đang tải…</p>
    );
  }
  const { title, detail } = result(order.data);
  return (
    <div className="max-w-3xl">
      <div role="status">
        <h1 className="display text-[2rem] sm:text-5xl">{title}</h1>
        <p className="mt-2">{detail}</p>
      </div>
      {order.data.payBefore && <PayOnline order={order.data} payBefore={order.data.payBefore} />}
      <Button asChild variant="secondary" className="mt-6">
        <Link href={`/don-hang/${code}`}>Xem đơn hàng</Link>
      </Button>
    </div>
  );
}

function result({ code, total, status, paymentStatus, payBefore }: Order) {
  if (payBefore) {
    return {
      title: "Đang chờ kết quả thanh toán",
      detail:
        "Trang tự cập nhật khi cổng thanh toán báo về. Nếu bạn đã trả tiền, đừng trả lại lần nữa. Nếu bạn chưa trả, hãy thử lại bên dưới.",
    };
  }
  if (status === "CANCELLED") {
    return {
      title: "Đơn đã hủy",
      detail:
        paymentStatus === "PAID"
          ? `Cửa hàng đã nhận ${formatMoney(total)} và sẽ hoàn lại cho bạn.`
          : "Đơn đã hủy nên không thanh toán được nữa. Nếu bạn đã trả tiền, cửa hàng sẽ hoàn lại.",
    };
  }
  return paymentStatus === "UNPAID"
    ? { title: "Đơn chưa thanh toán", detail: "Đơn này không thanh toán online." }
    : { title: "Đã thanh toán", detail: `Cửa hàng đã nhận tiền của đơn ${code}.` };
}
