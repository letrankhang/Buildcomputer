import type { Metadata } from "next";
import { CartView } from "@/features/cart/cart-view";

export const metadata: Metadata = { title: "Giỏ hàng", robots: { index: false } };

export default function CartPage() {
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">Giỏ hàng</h1>
      <CartView />
    </>
  );
}
