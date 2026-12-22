import type { Metadata } from "next";
import Link from "next/link";
import { getCards, getCategories } from "@/features/shop/catalog";
import { JsonLd } from "@/features/shop/json-ld";
import { ProductGrid } from "@/features/shop/product-grid";
import { siteUrl } from "@/lib/site";
import { connection } from "next/server";

export async function generateMetadata(): Promise<Metadata> {
  await connection();
  return { alternates: { canonical: siteUrl("/") } };
}

export default async function HomePage() {
  await connection();
  const [categories, newest] = await Promise.all([getCategories(), getCards("size=8", true)]);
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
      {newest.items.length > 0 && (
        <section className="mt-10">
          <h2 className="mb-4 text-2xl font-semibold">Sản phẩm mới</h2>
          <ProductGrid cards={newest.items} />
        </section>
      )}
    </>
  );
}
