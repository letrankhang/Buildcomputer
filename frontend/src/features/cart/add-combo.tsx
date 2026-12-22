"use client";

import { Button } from "@/components/ui/button";
import { useSession } from "@/lib/session";
import { addToCart, type Cart, getCart } from "./api";
import { useCartChange } from "./use-cart";

type AddComboProps = { name: string; products: { variantId: number; quantity: number }[] };

export function AddCombo({ name, products }: AddComboProps) {
  const ready = useSession((session) => session.status !== "loading");
  const add = useCartChange(async (): Promise<Cart> => {
    for (const { variantId, quantity } of products) {
      await addToCart(variantId, quantity);
    }
    return getCart();
  }, "Đã thêm combo vào giỏ hàng");
  return (
    <Button
      aria-label={`Thêm ${name} vào giỏ`}
      disabled={!ready}
      loading={add.isPending}
      onClick={() => add.mutate(undefined)}
    >
      Thêm cả bộ vào giỏ
    </Button>
  );
}
