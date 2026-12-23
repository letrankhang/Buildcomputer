import type { Metadata } from "next";
import { Button } from "@/components/ui/button";
import { EmptyState } from "@/components/empty-state";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Breadcrumbs } from "@/features/shop/breadcrumbs";
import { getCards, getCategories, getFilters } from "@/features/shop/catalog";
import { FilterForm } from "@/features/shop/filter-form";
import { PageLinks } from "@/features/shop/page-links";
import { ProductGrid } from "@/features/shop/product-grid";
import {
  apiQuery,
  isFiltered,
  pageLink,
  readQuery,
  type SearchParams,
} from "@/features/shop/search-query";
import { siteUrl } from "@/lib/site";

type PageProps = {
  params: Promise<{ category: string }>;
  searchParams: Promise<SearchParams>;
};

async function findCategory(slug: string) {
  for (const root of await getCategories()) {
    if (root.slug === slug) {
      return { category: root, path: [root] };
    }
    const child = root.children.find((each) => each.slug === slug);
    if (child) {
      return { category: child, path: [root, child] };
    }
  }
  return notFound();
}

export async function generateMetadata({ params, searchParams }: PageProps): Promise<Metadata> {
  const { category } = await findCategory((await params).category);
  const query = readQuery(await searchParams);
  const plain = !isFiltered(query) && query.sort === "NEWEST";
  const path = `/${category.slug}`;
  return {
    title: category.name,
    description: `Mua ${category.name} tại Buildcomputer: giá, thông số và tình trạng hàng.`,
    alternates: {
      canonical: siteUrl(plain ? pageLink(path, readQuery({}), query.page) : path),
    },
  };
}

export default async function CategoryPage({ params, searchParams }: PageProps) {
  const { category, path } = await findCategory((await params).category);
  const query = { ...readQuery(await searchParams), q: "" };
  const address = `/${category.slug}`;
  const [found, filters] = await Promise.all([
    getCards(apiQuery(query, category.slug), !isFiltered(query)),
    getFilters(category.slug),
  ]);
  return (
    <>
      <Breadcrumbs
        items={[
          { name: "Trang chủ", path: "/" },
          ...path.map(({ name, slug }) => ({ name, path: `/${slug}` })),
        ]}
      />
      <h1 className="mt-3 display text-[2rem] sm:text-5xl">{category.name}</h1>
      {category.children.length > 0 && (
        <ul className="mt-4 flex flex-wrap gap-2">
          {category.children.map(({ id, name, slug }) => (
            <li key={id}>
              <Link
                href={`/${slug}`}
                className="inline-block rounded-control border border-line px-3 py-1.5 text-sm hover:border-primary"
              >
                {name}
              </Link>
            </li>
          ))}
        </ul>
      )}
      <div className="mt-6 grid gap-8 lg:grid-cols-[15rem_1fr]">
        <FilterForm path={address} query={query} filters={filters} />
        <section aria-label="Sản phẩm" className="min-w-0">
          <h2 className="sr-only">Danh sách sản phẩm</h2>
          <p className="mb-4 text-sm text-ink-muted">{found.total} sản phẩm</p>
          {found.items.length > 0 ? (
            <ProductGrid cards={found.items} />
          ) : (
            <EmptyState
              text={
                isFiltered(query)
                  ? "Không có sản phẩm nào khớp bộ lọc. Hãy bỏ bớt điều kiện."
                  : "Danh mục này chưa có sản phẩm."
              }
            >
              <Button asChild>
                <Link href={isFiltered(query) ? address : "/"}>
                  {isFiltered(query) ? "Xem cả danh mục" : "Xem sản phẩm mới"}
                </Link>
              </Button>
            </EmptyState>
          )}
          <PageLinks path={address} query={query} size={found.size} total={found.total} />
        </section>
      </div>
    </>
  );
}
