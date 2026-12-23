"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";

export type NavItem = { href: string; label: string; inside?: string[] };

export function ShopNav({ items }: { items: NavItem[] }) {
  const pathname = usePathname();
  return (
    <nav
      aria-label="Danh mục"
      className="order-4 -mx-4 w-[calc(100%+2rem)] min-w-0 lg:order-0 lg:mx-0 lg:w-auto"
    >
      <ul className="flex overflow-x-auto px-1.5 text-sm whitespace-nowrap lg:px-0">
        {items.map(({ href, label, inside = [] }) => {
          const here = pathname === href;
          const current = here || inside.includes(pathname) || pathname.startsWith(`${href}/`);
          return (
            <li key={href}>
              <Link
                href={href}
                aria-current={here ? "page" : current ? "true" : undefined}
                className={cn(
                  "block rounded-full px-2.5 py-2 -outline-offset-2 hover:bg-surface-muted",
                  current && "bg-line font-medium hover:bg-line",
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
