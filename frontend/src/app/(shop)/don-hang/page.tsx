import type { Metadata } from "next";
import { RequireLogin } from "@/features/auth/require-login";
import { OrderList } from "@/features/order/order-list";

export const metadata: Metadata = { title: "Đơn hàng của bạn", robots: { index: false } };

export default function OrdersPage() {
  return (
    <>
      <h1 className="mb-6 display text-[2rem] sm:text-5xl">Đơn hàng của bạn</h1>
      <RequireLogin>
        <OrderList />
      </RequireLogin>
    </>
  );
}
