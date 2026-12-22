import type { Metadata } from "next";
import { CartView } from "@/features/cart/cart-view";

export const metadata: Metadata = { title: "Giỏ hàng", robots: { index: false } };

export default function CartPage() {
  return (
    <>
      <h1 className="text-3xl font-semibold">Giỏ hàng</h1>
      <CartView />
    </>
  );
}
