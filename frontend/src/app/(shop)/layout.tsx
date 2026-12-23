import type { Metadata } from "next";
import Link from "next/link";
import { connection } from "next/server";
import type { ReactNode } from "react";
import { AccountMenu } from "@/features/auth/account-menu";
import { CartLink } from "@/features/cart/cart-link";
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
    <div className="flex min-h-dvh flex-col">
      <a
        href="#noi-dung"
        className="sr-only focus:not-sr-only focus:absolute focus:top-2 focus:left-2 focus:z-50 focus:bg-surface focus:p-3"
      >
        Đến nội dung chính
      </a>
      <header className="z-30 border-b border-line bg-surface/80 backdrop-blur-xl backdrop-saturate-150 lg:sticky lg:top-0">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-5 px-4 py-1.5">
          <Link href="/" className="py-1.5 text-lg font-semibold tracking-tight">
            {shop?.name ?? "Buildcomputer"}
          </Link>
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
          <div className="order-3 mt-1 w-full lg:order-0 lg:mt-0 lg:ml-auto lg:w-auto lg:min-w-36 lg:flex-1">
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
        className="mx-auto w-full max-w-6xl flex-1 px-4 pt-10 pb-24 has-[>[data-wide]]:max-w-none has-[>[data-wide]]:p-0"
      >
        {children}
      </main>
      <CompareBar />
      <ShopFooter shop={shop} />
    </div>
  );
}
