import type { Metadata } from "next";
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
        <h1 className="text-3xl font-semibold">Tìm kiếm</h1>
        <p className="mt-4">Nhập tên hoặc mã sản phẩm vào ô tìm kiếm ở đầu trang.</p>
      </>
    );
  }
  const query = { ...readQuery({ q }), page };
  const found = await getCards(apiQuery(query, ""), false);
  return (
    <>
      <h1 className="text-3xl font-semibold wrap-anywhere">Kết quả cho “{q}”</h1>
      <p className="mt-2 mb-6 text-sm text-ink-muted">{found.total} sản phẩm</p>
      {found.items.length > 0 ? (
        <ProductGrid cards={found.items} />
      ) : (
        <p>Không tìm thấy sản phẩm nào. Hãy thử từ ngắn hơn hoặc mã sản phẩm.</p>
      )}
      <PageLinks path="/tim-kiem" query={query} size={found.size} total={found.total} />
    </>
  );
}
