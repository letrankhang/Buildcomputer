import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { RequireLogin } from "@/features/auth/require-login";
import { OrderView } from "@/features/order/order-view";

export const metadata: Metadata = { title: "Đơn hàng", robots: { index: false } };

export default async function OrderPage({ params }: { params: Promise<{ code: string }> }) {
  const { code } = await params;
  if (!/^DH[2-9A-Z]{8}$/.test(code)) {
    notFound();
  }
  return (
    <RequireLogin>
      <OrderView code={code} />
    </RequireLogin>
  );
}
