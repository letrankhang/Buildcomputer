import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { OrderDetail } from "@/features/admin-order/order-detail";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { isOrderCode } from "@/lib/orders";

export const metadata: Metadata = { title: "Đơn hàng" };

export default async function Page({ params }: { params: Promise<{ code: string }> }) {
  const { code } = await params;
  if (!isOrderCode(code)) {
    notFound();
  }
  return (
    <RequirePermission name="order:read">
      <OrderDetail code={code} />
    </RequirePermission>
  );
}
