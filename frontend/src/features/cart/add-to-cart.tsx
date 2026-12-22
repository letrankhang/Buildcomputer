"use client";

import { Button } from "@/components/ui/button";
import { useChosenVariant } from "@/lib/chosen-variant";
import { useSession } from "@/lib/session";
import { addToCart } from "./api";
import { useCartChange } from "./use-cart";

export function AddToCart() {
  const variant = useChosenVariant();
  const ready = useSession((session) => session.status !== "loading");
  const add = useCartChange((id: number) => addToCart(id, 1), "Đã thêm vào giỏ hàng");
  if (!variant?.inStock) {
    return null;
  }
  return (
    <Button
      className="mt-6 w-full sm:w-auto"
      disabled={!ready}
      loading={add.isPending}
      onClick={() => add.mutate(variant.id)}
    >
      Thêm vào giỏ
    </Button>
  );
}
