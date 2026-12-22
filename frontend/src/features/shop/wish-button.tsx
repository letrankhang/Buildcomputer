"use client";

import Link from "next/link";
import { Button } from "@/components/ui/button";
import { useWishlist } from "./use-wishlist";

export function WishButton({ productId, path }: { productId: number; path: string }) {
  const { status, list, change } = useWishlist();
  if (status === "anonymous") {
    return (
      <Button variant="secondary" asChild>
        <Link href={`/dang-nhap?next=${encodeURIComponent(path)}`}>Thêm vào yêu thích</Link>
      </Button>
    );
  }
  const wished = list.data?.some(({ id }) => id === productId) ?? false;
  return (
    <Button
      variant="secondary"
      aria-pressed={wished}
      disabled={!list.data}
      loading={change.isPending}
      onClick={() => change.mutate({ id: productId, wished: !wished })}
    >
      {wished ? "Bỏ yêu thích" : "Thêm vào yêu thích"}
    </Button>
  );
}
