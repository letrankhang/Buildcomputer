"use client";

import { ShoppingBag } from "lucide-react";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { useCart } from "./use-cart";

export function CartLink() {
  const count = useCart().data?.count ?? 0;
  return (
    <Button asChild variant="ghost" size="sm">
      <Link href="/gio-hang" title="Giỏ hàng" className="relative px-2">
        <ShoppingBag aria-hidden className="size-5" />
        <span className="sr-only">
          Giỏ hàng
          {count > 0 && ` (${count})`}
        </span>
        {count > 0 && (
          <span
            aria-hidden
            className="absolute right-0 bottom-0.5 min-w-4.5 rounded-control bg-gold px-1 text-center text-xs font-semibold text-ink"
          >
            {count}
          </span>
        )}
      </Link>
    </Button>
  );
}
