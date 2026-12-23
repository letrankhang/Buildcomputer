import Link from "next/link";
import { JsonLd } from "./json-ld";
import { siteUrl } from "@/lib/site";

export function Breadcrumbs({ items }: { items: { name: string; path: string }[] }) {
  return (
    <>
      <nav aria-label="Đường dẫn" className="text-sm text-ink-muted">
        <ol className="flex flex-wrap gap-x-2">
          {items.map(({ name, path }, index) => (
            <li key={path} className="flex items-center gap-x-2">
              {index > 0 && <span aria-hidden>/</span>}
              {index === items.length - 1 ? (
                <span aria-current="page">{name}</span>
              ) : (
                <Link href={path} className="inline-block py-1 hover:underline">
                  {name}
                </Link>
              )}
            </li>
          ))}
        </ol>
      </nav>
      <JsonLd
        data={{
          "@context": "https://schema.org",
          "@type": "BreadcrumbList",
          itemListElement: items.map(({ name, path }, index) => ({
            "@type": "ListItem",
            position: index + 1,
            name,
            item: siteUrl(path),
          })),
        }}
      />
    </>
  );
}
