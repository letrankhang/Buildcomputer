"use client";

import Link from "next/link";
import { EmptyState } from "@/components/empty-state";
import { Button } from "@/components/ui/button";
import { LoadError } from "@/components/ui/load-error";
import { ProductGrid } from "./product-grid";
import { useWishlist } from "./use-wishlist";

export function Wishlist() {
  const { list, change } = useWishlist();
  if (list.error) {
    return <LoadError error={list.error} retry={() => void list.refetch()} />;
  }
  if (!list.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  if (list.data.length === 0) {
    return (
      <EmptyState text="Bạn chưa lưu sản phẩm nào. Mở một sản phẩm rồi bấm “Thêm vào yêu thích”.">
        <Button asChild>
          <Link href="/">Xem sản phẩm</Link>
        </Button>
      </EmptyState>
    );
  }
  return (
    <ProductGrid
      cards={list.data}
      action={({ id, name }) => (
        <Button
          size="sm"
          variant="secondary"
          aria-label={`Bỏ ${name} khỏi yêu thích`}
          disabled={change.isPending}
          onClick={() => change.mutate({ id, wished: false })}
        >
          Bỏ yêu thích
        </Button>
      )}
    />
  );
}
