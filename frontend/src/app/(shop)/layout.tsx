import Link from "next/link";
import { connection } from "next/server";
import type { ReactNode } from "react";
import { AccountMenu } from "@/features/auth/account-menu";
import { CartLink } from "@/features/cart/cart-link";
import { getCategories, getShopInfo } from "@/features/shop/catalog";
import { CompareBar } from "@/features/shop/compare-bar";
import { SearchBox } from "@/features/shop/search-box";

export default async function ShopLayout({ children }: { children: ReactNode }) {
  await connection();
  // Why: a customer can still log in and read a page while the API cannot list categories.
  const [categories, shop] = await Promise.all([
    getCategories().catch(() => []),
    getShopInfo().catch(() => undefined),
  ]);
  return (
    <div className="flex min-h-dvh flex-col">
      <a
        href="#noi-dung"
        className="sr-only focus:not-sr-only focus:absolute focus:top-2 focus:left-2 focus:z-50 focus:bg-surface focus:p-3"
      >
        Đến nội dung chính
      </a>
      <header className="border-b border-line">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-x-6 gap-y-2 px-4 py-2.5">
          <Link href="/" className="text-lg font-semibold">
            {shop?.name ?? "Buildcomputer"}
          </Link>
          <div className="order-last w-full md:order-0 md:w-auto md:flex-1">
            <SearchBox />
          </div>
          <div className="flex min-h-9 items-center">
            <CartLink />
            <AccountMenu />
          </div>
        </div>
        <nav aria-label="Danh mục" className="mx-auto max-w-6xl px-4">
          <ul className="flex flex-wrap gap-x-6">
            <li>
              <Link href="/build-pc" className="inline-block py-2 font-semibold hover:underline">
                Build PC
              </Link>
            </li>
            <li>
              <Link href="/khuyen-mai" className="inline-block py-2 hover:underline">
                Khuyến mãi
              </Link>
            </li>
            <li>
              <Link href="/tin-tuc" className="inline-block py-2 hover:underline">
                Tin tức
              </Link>
            </li>
            {categories.map(({ id, name, slug }) => (
              <li key={id}>
                <Link href={`/${slug}`} className="inline-block py-2 hover:underline">
                  {name}
                </Link>
              </li>
            ))}
          </ul>
        </nav>
      </header>
      <main id="noi-dung" className="mx-auto w-full max-w-6xl flex-1 px-4 py-8">
        {children}
      </main>
      <CompareBar />
      <footer className="border-t border-line bg-surface-muted">
        <address className="mx-auto flex max-w-6xl flex-col gap-1 px-4 py-6 text-sm text-ink-muted not-italic">
          <span className="font-medium">{shop?.name ?? "Buildcomputer"}</span>
          {shop?.address && <span className="wrap-anywhere">{shop.address}</span>}
          {shop?.hotline && (
            <a
              href={`tel:${shop.hotline.replace(/[^\d+]/g, "")}`}
              className="w-fit hover:underline"
            >
              {shop.hotline}
            </a>
          )}
          {shop?.email && (
            <a href={`mailto:${shop.email}`} className="w-fit hover:underline">
              {shop.email}
            </a>
          )}
          <Link href="/lien-he" className="w-fit hover:underline">
            Gửi câu hỏi cho cửa hàng
          </Link>
        </address>
      </footer>
    </div>
  );
}
