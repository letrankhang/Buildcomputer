"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";

export type NavItem = { href: string; label: string; inside?: string[] };

export function ShopNav({ items }: { items: NavItem[] }) {
  const pathname = usePathname();
  return (
    <nav aria-label="Danh mục" className="bg-board text-on-board">
      <ul className="mx-auto flex max-w-6xl overflow-x-auto px-1 text-sm whitespace-nowrap">
        {items.map(({ href, label, inside = [] }) => {
          const here = pathname === href;
          const current = here || inside.includes(pathname) || pathname.startsWith(`${href}/`);
          return (
            <li key={href}>
              <Link
                href={href}
                aria-current={here ? "page" : current ? "true" : undefined}
                className={cn(
                  "block border-b-3 border-transparent px-3 pt-2.5 pb-2 -outline-offset-2 outline-on-board hover:border-on-board-muted",
                  current && "border-gold font-medium hover:border-gold",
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
