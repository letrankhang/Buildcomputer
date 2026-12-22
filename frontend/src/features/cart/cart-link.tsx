"use client";

import Link from "next/link";
import { Button } from "@/components/ui/button";
import { useCart } from "./use-cart";

export function CartLink() {
  const count = useCart().data?.count ?? 0;
  return (
    <Button asChild variant="ghost" size="sm">
      <Link href="/gio-hang">Giỏ hàng{count > 0 && ` (${count})`}</Link>
    </Button>
  );
}
