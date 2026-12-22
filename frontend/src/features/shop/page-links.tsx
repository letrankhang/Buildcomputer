import Link from "next/link";
import { Button } from "@/components/ui/button";
import { pageLink, type ShopQuery } from "./search-query";

type PageLinksProps = { path: string; query: ShopQuery; size: number; total: number };

export function PageLinks({ path, query, size, total }: PageLinksProps) {
  const pages = Math.ceil(total / size);
  const { page } = query;
  if (pages <= 1) {
    return null;
  }
  return (
    <nav aria-label="Phân trang" className="mt-10 flex flex-wrap items-center gap-3">
      {page > 1 && (
        <Button asChild variant="secondary" size="sm">
          <Link href={pageLink(path, query, page - 1)}>Trang trước</Link>
        </Button>
      )}
      <span className="text-sm">
        Trang {page}/{pages}
      </span>
      {page < pages && (
        <Button asChild variant="secondary" size="sm">
          <Link href={pageLink(path, query, page + 1)}>Trang sau</Link>
        </Button>
      )}
    </nav>
  );
}
