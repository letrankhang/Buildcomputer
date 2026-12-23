import type { Metadata } from "next";
import { EditAddress } from "@/features/account/address-book";
import { RequireLogin } from "@/features/auth/require-login";
import { Checkout } from "@/features/cart/checkout";

export const metadata: Metadata = { title: "Đặt hàng", robots: { index: false } };

export default function CheckoutPage() {
  return (
    <>
      <h1 className="mb-6 display text-[2rem] sm:text-5xl">Đặt hàng</h1>
      <RequireLogin>
        <Checkout addAddress={<EditAddress />} />
      </RequireLogin>
    </>
  );
}
