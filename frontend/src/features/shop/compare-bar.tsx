"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Button } from "@/components/ui/button";
import { clearCompareList, comparePath, useCompareList } from "./compare-list";

export function CompareBar() {
  const products = useCompareList((list) => list.products);
  const pathname = usePathname();
  if (products.length === 0 || pathname === "/so-sanh") {
    return null;
  }
  return (
    <section
      aria-label="Danh sách so sánh"
      className="sticky bottom-0 border-t border-line bg-surface"
    >
      <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-3 px-4 py-3">
        <p className="min-w-0 flex-1 basis-60 truncate">
          {products.map(({ name }) => name).join(", ")}
        </p>
        <Button size="sm" asChild>
          <Link href={comparePath(products.map(({ id }) => id))}>So sánh ({products.length})</Link>
        </Button>
        <Button size="sm" variant="secondary" onClick={clearCompareList}>
          Bỏ danh sách
        </Button>
      </div>
    </section>
  );
}
