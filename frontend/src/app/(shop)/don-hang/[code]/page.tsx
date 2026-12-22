import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { RequireLogin } from "@/features/auth/require-login";
import { OrderInvoices } from "@/features/invoice/order-invoices";
import { OrderView } from "@/features/order/order-view";
import { OrderWarranty } from "@/features/warranty/order-warranty";
import { WaitingReviews } from "@/features/review/waiting-reviews";
import { isOrderCode } from "@/lib/orders";

export const metadata: Metadata = { title: "Đơn hàng", robots: { index: false } };

export default async function OrderPage({ params }: { params: Promise<{ code: string }> }) {
  const { code } = await params;
  if (!isOrderCode(code)) {
    notFound();
  }
  return (
    <RequireLogin>
      <OrderView code={code} />
      <OrderInvoices code={code} />
      <OrderWarranty code={code} />
      <WaitingReviews code={code} />
    </RequireLogin>
  );
}
