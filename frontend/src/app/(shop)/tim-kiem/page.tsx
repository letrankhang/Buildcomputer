import type { Metadata } from "next";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/empty-state";
import { getCards } from "@/features/shop/catalog";
import { PageLinks } from "@/features/shop/page-links";
import { ProductGrid } from "@/features/shop/product-grid";
import { apiQuery, readQuery, type SearchParams } from "@/features/shop/search-query";

export const metadata: Metadata = { title: "Tìm kiếm", robots: { index: false } };

export default async function SearchPage({
  searchParams,
}: {
  searchParams: Promise<SearchParams>;
}) {
  const { q, page } = readQuery(await searchParams);
  if (!q) {
    return (
      <>
        <h1 className="display text-[2rem] sm:text-5xl">Tìm kiếm</h1>
        <p className="mt-4">Nhập tên hoặc mã sản phẩm vào ô tìm kiếm ở đầu trang.</p>
      </>
    );
  }
  const query = { ...readQuery({ q }), page };
  const found = await getCards(apiQuery(query, ""), false);
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl wrap-anywhere">Kết quả cho “{q}”</h1>
      <p className="mt-2 mb-6 text-sm text-ink-muted">{found.total} sản phẩm</p>
      {found.items.length > 0 ? (
        <>
          <h2 className="sr-only">Danh sách sản phẩm</h2>
          <ProductGrid cards={found.items} />
        </>
      ) : (
        <EmptyState text="Không tìm thấy sản phẩm nào. Hãy thử từ ngắn hơn hoặc mã sản phẩm.">
          <Button asChild>
            <Link href="/linh-kien">Xem linh kiện</Link>
          </Button>
          <Button asChild variant="secondary">
            <Link href="/laptop">Xem laptop</Link>
          </Button>
        </EmptyState>
      )}
      <PageLinks path="/tim-kiem" query={query} size={found.size} total={found.total} />
    </>
  );
}
