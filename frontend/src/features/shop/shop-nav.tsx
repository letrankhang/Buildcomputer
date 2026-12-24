"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";

export type NavItem = { href: string; label: string; inside?: string[] };

export function ShopNav({ items }: { items: NavItem[] }) {
  const pathname = usePathname();
  return (
    <nav aria-label="Danh mục">
      <ul className="flex overflow-x-auto px-1 text-xs whitespace-nowrap">
        {items.map(({ href, label, inside = [] }) => {
          const here = pathname === href;
          const current = here || inside.includes(pathname) || pathname.startsWith(`${href}/`);
          return (
            <li key={href}>
              <Link
                href={href}
                aria-current={here ? "page" : current ? "true" : undefined}
                className={cn(
                  "block px-3 py-3.5 text-ink/80 -outline-offset-2 hover:text-ink",
                  current && "font-semibold text-ink",
                )}
              >
                {label}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
