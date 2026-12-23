import type { Metadata } from "next";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/empty-state";
import Link from "next/link";
import { getComparison } from "@/features/shop/catalog";
import { MAX_COMPARED } from "@/features/shop/compare-list";
import { CompareTable } from "@/features/shop/compare-table";

export const metadata: Metadata = { title: "So sánh sản phẩm", robots: { index: false } };

type PageProps = { searchParams: Promise<{ ids?: string | string[] }> };

export default async function ComparePage({ searchParams }: PageProps) {
  const ids = [...new Set([(await searchParams).ids ?? []].flat())]
    .filter((id) => /^\d{1,15}$/.test(id))
    .slice(0, MAX_COMPARED);
  const comparison = ids.length > 0 ? await getComparison(ids) : undefined;
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">So sánh sản phẩm</h1>
      {comparison && comparison.products.length > 0 ? (
        <CompareTable {...comparison} />
      ) : (
        <EmptyState
          text={`Chưa có sản phẩm nào để so sánh. Mở một sản phẩm rồi bấm “Thêm vào so sánh”, tối đa ${MAX_COMPARED} sản phẩm cùng danh mục.`}
        >
          <Button asChild>
            <Link href="/">Về trang chủ</Link>
          </Button>
        </EmptyState>
      )}
    </>
  );
}
