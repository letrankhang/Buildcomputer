import type { Metadata } from "next";
import { ArticleList } from "@/features/shop/article-list";
import { getArticles } from "@/features/shop/catalog";
import { PageLinks } from "@/features/shop/page-links";
import { readQuery, type SearchParams } from "@/features/shop/search-query";
import { siteUrl } from "@/lib/site";

const SIZE = 12;

type PageProps = { searchParams: Promise<SearchParams> };

export async function generateMetadata({ searchParams }: PageProps): Promise<Metadata> {
  const { page } = readQuery(await searchParams);
  return {
    title: "Tin tức, tư vấn",
    description: "Tin công nghệ và tư vấn chọn máy tính, laptop, linh kiện.",
    alternates: { canonical: siteUrl(page > 1 ? `/tin-tuc?page=${page}` : "/tin-tuc") },
  };
}

export default async function NewsPage({ searchParams }: PageProps) {
  const { page } = readQuery(await searchParams);
  const { items, total } = await getArticles(page - 1, SIZE);
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">Tin tức, tư vấn</h1>
      <div className="mt-6">
        {items.length === 0 ? (
          <p>Chưa có bài viết nào.</p>
        ) : (
          <>
            <h2 className="sr-only">Danh sách bài viết</h2>
            <ArticleList articles={items} />
          </>
        )}
      </div>
      <PageLinks
        path="/tin-tuc"
        query={readQuery({ page: String(page) })}
        size={SIZE}
        total={total}
      />
    </>
  );
}
