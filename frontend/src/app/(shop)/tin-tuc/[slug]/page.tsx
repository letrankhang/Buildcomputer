import type { Metadata } from "next";
import Image from "next/image";
import { notFound } from "next/navigation";
import { ArticleBody } from "@/features/shop/article-body";
import { Breadcrumbs } from "@/features/shop/breadcrumbs";
import { getArticle } from "@/features/shop/catalog";
import { JsonLd } from "@/features/shop/json-ld";
import { formatDateTime } from "@/lib/format";
import { siteUrl } from "@/lib/site";

type PageProps = { params: Promise<{ slug: string }> };

async function findArticle({ params }: PageProps) {
  const { slug } = await params;
  if (!/^[a-z0-9-]{1,200}$/.test(slug)) {
    notFound();
  }
  return getArticle(slug);
}

export async function generateMetadata(props: PageProps): Promise<Metadata> {
  const { title, summary, slug, coverUrl } = (await findArticle(props)).summary;
  const url = siteUrl(`/tin-tuc/${slug}`);
  return {
    title,
    description: summary,
    alternates: { canonical: url },
    openGraph: {
      title,
      description: summary,
      url,
      locale: "vi_VN",
      images: coverUrl ? [siteUrl(coverUrl)] : [],
    },
  };
}

export default async function ArticlePage(props: PageProps) {
  const { summary, content, updatedAt } = await findArticle(props);
  const { title, slug, coverUrl, publishedAt } = summary;
  return (
    <article className="mx-auto max-w-3xl">
      <JsonLd
        data={{
          "@context": "https://schema.org",
          "@type": "Article",
          headline: title,
          description: summary.summary,
          datePublished: publishedAt,
          dateModified: updatedAt,
          url: siteUrl(`/tin-tuc/${slug}`),
          ...(coverUrl && { image: siteUrl(coverUrl) }),
        }}
      />
      <Breadcrumbs
        items={[
          { name: "Trang chủ", path: "/" },
          { name: "Tin tức", path: "/tin-tuc" },
          { name: title, path: `/tin-tuc/${slug}` },
        ]}
      />
      <h1 className="mt-4 text-3xl font-semibold text-balance wrap-anywhere">{title}</h1>
      <p className="mt-2 text-sm text-ink-muted">{formatDateTime(publishedAt)}</p>
      {coverUrl && (
        <Image
          src={coverUrl}
          alt=""
          width={1600}
          height={900}
          priority
          className="mt-6 aspect-video w-full rounded-panel object-cover"
        />
      )}
      <div className="mt-6">
        <ArticleBody nodes={content} />
      </div>
    </article>
  );
}
