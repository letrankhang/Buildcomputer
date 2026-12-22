import type { Metadata } from "next";
import Link from "next/link";
import { ArticleList } from "@/features/shop/article-list";
import { Banners } from "@/features/shop/banners";
import {
  getArticles,
  getBanners,
  getCards,
  getCategories,
  getPromotions,
} from "@/features/shop/catalog";
import { JsonLd } from "@/features/shop/json-ld";
import { ProductGrid } from "@/features/shop/product-grid";
import { FlashSale } from "@/features/shop/promotions";
import { siteUrl } from "@/lib/site";
import { connection } from "next/server";

export async function generateMetadata(): Promise<Metadata> {
  await connection();
  return { alternates: { canonical: siteUrl("/") } };
}

export default async function HomePage() {
  await connection();
  const [categories, newest, { flashSale }, banners, news] = await Promise.all([
    getCategories(),
    getCards("size=8", true),
    getPromotions(),
    getBanners(),
    getArticles(0, 3),
  ]);
  return (
    <>
      <JsonLd
        data={{
          "@context": "https://schema.org",
          "@type": "Organization",
          name: "Buildcomputer",
          url: siteUrl("/"),
        }}
      />
      <Banners banners={banners} />
      <h1 className="text-3xl font-semibold text-balance sm:text-4xl">
        Máy tính, laptop và linh kiện
      </h1>
      <ul className="mt-6 flex flex-wrap gap-2">
        {categories
          .flatMap(({ children }) => children)
          .map(({ id, name, slug }) => (
            <li key={id}>
              <Link
                href={`/${slug}`}
                className="inline-block rounded-control border border-line-strong px-3 py-2 hover:bg-surface-muted"
              >
                {name}
              </Link>
            </li>
          ))}
      </ul>
      {flashSale.length > 0 && (
        <section className="mt-10">
          <div className="mb-4 flex flex-wrap items-baseline justify-between gap-x-4">
            <h2 className="text-2xl font-semibold">Flash Sale</h2>
            <Link href="/khuyen-mai" className="underline">
              Xem tất cả khuyến mãi
            </Link>
          </div>
          <FlashSale offers={flashSale.slice(0, 4)} />
        </section>
      )}
      {newest.items.length > 0 && (
        <section className="mt-10">
          <h2 className="mb-4 text-2xl font-semibold">Sản phẩm mới</h2>
          <ProductGrid cards={newest.items} />
        </section>
      )}
      {news.items.length > 0 && (
        <section className="mt-10">
          <div className="mb-4 flex flex-wrap items-baseline justify-between gap-x-4">
            <h2 className="text-2xl font-semibold">Tin tức, tư vấn</h2>
            <Link href="/tin-tuc" className="underline">
              Xem tất cả bài viết
            </Link>
          </div>
          <ArticleList articles={news.items} />
        </section>
      )}
    </>
  );
}
