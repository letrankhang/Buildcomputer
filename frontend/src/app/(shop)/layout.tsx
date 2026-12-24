import type { Metadata } from "next";
import Link from "next/link";
import { connection } from "next/server";
import type { ReactNode } from "react";
import { Logo } from "@/components/logo";
import { AccountMenu } from "@/features/auth/account-menu";
import { CartLink } from "@/features/cart/cart-link";
import { ChatWidget } from "@/features/chat/chat-widget";
import { getCategories, getShopInfo } from "@/features/shop/catalog";
import { CompareBar } from "@/features/shop/compare-bar";
import { SearchBox } from "@/features/shop/search-box";
import { ShopFooter } from "@/features/shop/shop-footer";
import { ShopNav } from "@/features/shop/shop-nav";
import { siteUrl } from "@/lib/site";

export async function generateMetadata(): Promise<Metadata> {
  await connection();
  return { metadataBase: new URL(siteUrl("/")) };
}

export default async function ShopLayout({ children }: { children: ReactNode }) {
  await connection();
  // Why: a customer can still log in and read a page while the API cannot list categories.
  const [categories, shop] = await Promise.all([
    getCategories().catch(() => []),
    getShopInfo().catch(() => undefined),
  ]);
  return (
    <div className="flex min-h-dvh flex-col has-data-grid:bg-surface-muted">
      <a
        href="#noi-dung"
        className="sr-only focus:not-sr-only focus:absolute focus:top-2 focus:left-2 focus:z-50 focus:bg-surface focus:p-3"
      >
        Đến nội dung chính
      </a>
      <header className="z-30 border-b border-control bg-surface lg:sticky lg:top-0">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-4 px-4 pt-1.5 lg:h-12 lg:flex-nowrap lg:pt-0">
          <Link href="/" className="flex shrink-0">
            <Logo name={shop?.name ?? "Buildcomputer"} />
          </Link>
          <div className="order-4 -mx-4 w-[calc(100%+2rem)] lg:order-0 lg:mx-0 lg:w-auto lg:min-w-0 lg:flex-1">
            <ShopNav
              items={[
                { href: "/build-pc", label: "Build PC" },
                ...categories.map(({ name, slug, children: inside }) => ({
                  href: `/${slug}`,
                  label: name,
                  inside: inside.map((each) => `/${each.slug}`),
                })),
                { href: "/khuyen-mai", label: "Khuyến mãi" },
                { href: "/tin-tuc", label: "Tin tức" },
              ]}
            />
          </div>
          <div className="order-3 mt-1 w-full lg:order-0 lg:mt-0 lg:w-56 lg:shrink-0">
            <SearchBox />
          </div>
          <div className="order-2 ml-auto flex min-h-9 items-center lg:order-0 lg:ml-0">
            <CartLink />
            <AccountMenu />
          </div>
        </div>
      </header>
      <main
        id="noi-dung"
        className="mx-auto w-full max-w-6xl flex-1 px-4 pt-8 pb-22 has-[>[data-wide]]:max-w-none has-[>[data-wide]]:p-0"
      >
        {children}
      </main>
      <div className="sticky bottom-0 z-20">
        <ChatWidget />
        <CompareBar />
      </div>
      <ShopFooter shop={shop} />
    </div>
  );
}
