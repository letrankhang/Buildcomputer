import Image from "next/image";
import Link from "next/link";
import { formatDateTime } from "@/lib/format";
import type { ArticleSummary } from "./catalog";

export function ArticleList({ articles }: { articles: ArticleSummary[] }) {
  return (
    <ul className="grid gap-x-5 gap-y-10 sm:grid-cols-2 lg:grid-cols-3">
      {articles.map(({ slug, title, summary, coverUrl, publishedAt }) => (
        <li key={slug} className="flex flex-col gap-2">
          {coverUrl && (
            <Image
              src={coverUrl}
              alt=""
              width={800}
              height={450}
              className="aspect-video w-full rounded-panel object-cover"
            />
          )}
          <h3 className="text-lg font-semibold wrap-anywhere">
            <Link href={`/tin-tuc/${slug}`} className="hover:underline">
              {title}
            </Link>
          </h3>
          <p className="wrap-anywhere">{summary}</p>
          <p className="text-sm text-ink-muted">{formatDateTime(publishedAt)}</p>
        </li>
      ))}
    </ul>
  );
}
