import type { Metadata } from "next";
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
      <h1 className="text-3xl font-semibold">So sánh sản phẩm</h1>
      {comparison && comparison.products.length > 0 ? (
        <CompareTable {...comparison} />
      ) : (
        <p className="mt-4">
          Chưa có sản phẩm nào để so sánh. Mở một sản phẩm rồi bấm “Thêm vào so sánh”, tối đa{" "}
          {MAX_COMPARED} sản phẩm cùng danh mục.{" "}
          <Link href="/" className="underline">
            Về trang chủ
          </Link>
        </p>
      )}
    </>
  );
}
