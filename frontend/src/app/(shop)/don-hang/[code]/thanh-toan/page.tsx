import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { RequireLogin } from "@/features/auth/require-login";
import { PaymentResult } from "@/features/order/payment-result";
import { isOrderCode } from "@/lib/orders";

export const metadata: Metadata = { title: "Kết quả thanh toán", robots: { index: false } };

export default async function PaymentPage({ params }: { params: Promise<{ code: string }> }) {
  const { code } = await params;
  if (!isOrderCode(code)) {
    notFound();
  }
  return (
    <RequireLogin>
      <PaymentResult code={code} />
    </RequireLogin>
  );
}
