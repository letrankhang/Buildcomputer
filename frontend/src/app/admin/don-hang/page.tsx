import type { Metadata } from "next";
import { Suspense } from "react";
import { OrderList } from "@/features/admin-order/order-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Đơn hàng" };

export default function Page() {
  return (
    <RequirePermission name="order:read">
      <Suspense>
        <OrderList />
      </Suspense>
    </RequirePermission>
  );
}
