import type { Metadata } from "next";
import Link from "next/link";
import { connection } from "next/server";
import type { ReactNode } from "react";
import { Laptop } from "@/components/laptop";
import { Button } from "@/components/ui/button";
import { BuildShowcase } from "@/features/builder/build-showcase";
import { Hero, type PartKind } from "@/features/home/hero";
import { ArticleList } from "@/features/shop/article-list";
import { Banners } from "@/features/shop/banners";
import {
  type BuildTemplate,
  getArticles,
  getBanners,
  getBestBuild,
  getCards,
  getCategories,
  getCheapestPrice,
  getPromotions,
  getShopInfo,
} from "@/features/shop/catalog";
import { JsonLd } from "@/features/shop/json-ld";
import { ProductGrid } from "@/features/shop/product-grid";
import { FlashSale } from "@/features/shop/promotions";
import { siteUrl } from "@/lib/site";
import { cn } from "@/lib/utils";

const TITLE = "Buildcomputer: mua PC, laptop, linh kiện và tự chọn cấu hình";
const DESCRIPTION =
  "Mua PC, laptop và linh kiện máy tính. Tự chọn cấu hình, xem ngay linh kiện có tương thích không, giá và tình trạng hàng cập nhật theo cửa hàng.";

const PARTS: Omit<PartKind, "from">[] = [
  { slot: "CPU", slug: "cpu", name: "CPU" },
  { slot: "MAINBOARD", slug: "mainboard", name: "Mainboard" },
  { slot: "RAM", slug: "ram", name: "RAM" },
  { slot: "GPU", slug: "card-do-hoa", name: "Card đồ họa" },
  { slot: "STORAGE", slug: "o-cung", name: "Ổ cứng" },
  { slot: "COOLER", slug: "tan-nhiet", name: "Tản nhiệt" },
  { slot: "PSU", slug: "nguon-may-tinh", name: "Nguồn" },
  { slot: "CASE", slug: "vo-may-tinh", name: "Vỏ máy" },
];
const SHELVES = [
  { slug: "laptop", title: "Laptop", more: "Xem tất cả laptop" },
  { slug: "card-do-hoa", title: "Card đồ họa", more: "Xem tất cả card đồ họa" },
  { slug: "cpu", title: "CPU", more: "Xem tất cả CPU" },
];
const SHOWN: BuildTemplate["purpose"][] = ["GAMING", "GRAPHICS", "OFFICE", "STREAMING"];

export async function generateMetadata(): Promise<Metadata> {
  await connection();
  const url = siteUrl("/");
  return {
    title: { absolute: TITLE },
    description: DESCRIPTION,
    alternates: { canonical: url },
    openGraph: { title: TITLE, description: DESCRIPTION, url, type: "website", locale: "vi_VN" },
  };
}

export default async function HomePage() {
  await connection();
  const [categories, newest, { flashSale }, banners, news, shop, builds, parts, shelves] =
    await Promise.all([
      getCategories(),
      getCards("size=8", true),
      getPromotions(),
      getBanners(),
      getArticles(0, 3),
      getShopInfo(),
      Promise.all(SHOWN.map((purpose) => getBestBuild(purpose).catch(() => undefined))),
      Promise.all(
        PARTS.map(async (part) => ({
          ...part,
          from: await getCheapestPrice(part.slug).catch(() => undefined),
        })),
      ),
      Promise.all(
        SHELVES.map(async (shelf) => ({
          ...shelf,
          cards: (await getCards(`category=${shelf.slug}&size=4`, true)).items,
        })),
      ),
    ]);
  const shown = builds.filter((build) => build !== undefined);
  const laptops = categories.find(({ slug }) => slug === "laptop")?.children ?? [];
  const url = siteUrl("/");
  return (
    <div data-wide>
      <JsonLd
        data={{
          "@context": "https://schema.org",
          "@graph": [
            {
              "@type": "Organization",
              "@id": `${url}#shop`,
              name: shop.name,
              url,
              logo: siteUrl("/apple-icon.png"),
              telephone: shop.hotline || undefined,
              email: shop.email || undefined,
              address: shop.address || undefined,
            },
            {
              "@type": "WebSite",
              name: shop.name,
              url,
              inLanguage: "vi",
              publisher: { "@id": `${url}#shop` },
            },
          ],
        }}
      />
      <Hero parts={parts} />
      {banners.length > 0 && (
        <div className="mx-auto max-w-6xl px-4 pt-6 pb-22">
          <Banners banners={banners} />
        </div>
      )}
      {flashSale.length > 0 && (
        <Section muted title="Flash Sale" href="/khuyen-mai" more="Xem tất cả khuyến mãi">
          <FlashSale offers={flashSale.slice(0, 4)} />
        </Section>
      )}
      {shown.length > 0 && (
        <Section
          title="Cấu hình đã ghép sẵn"
          intro="Mọi món đều còn hàng và đã qua kiểm tra tương thích."
          href="/goi-y-cau-hinh"
          more="Tìm theo ngân sách"
        >
          <BuildShowcase builds={shown} />
        </Section>
      )}
      {shelves
        .filter(({ cards }) => cards.length > 0)
        .map(({ slug, title, more, cards }) => (
          <Section muted key={slug} title={title} href={`/${slug}`} more={more}>
            <ProductGrid cards={cards} />
          </Section>
        ))}
      {laptops.length > 0 && (
        <section className="overflow-hidden bg-surface">
          <div className="mx-auto grid max-w-6xl items-center gap-10 px-4 py-22 lg:grid-cols-2">
            <div>
              <h2 className="display text-3xl sm:text-5xl">Laptop theo việc bạn làm</h2>
              <p className="mt-4 text-ink-muted">Lọc tiếp theo RAM, màn hình, khối lượng và giá.</p>
              <ul className="mt-6 flex flex-wrap gap-2">
                {laptops.map(({ id, name, slug }) => (
                  <li key={id}>
                    <Button asChild variant="secondary">
                      <Link href={`/${slug}`}>{name}</Link>
                    </Button>
                  </li>
                ))}
              </ul>
            </div>
            <Laptop className="w-full lg:w-[135%]" />
          </div>
        </section>
      )}
      {newest.items.length > 0 && (
        <Section muted title="Sản phẩm mới">
          <ProductGrid cards={newest.items} />
        </Section>
      )}
      {news.items.length > 0 && (
        <Section title="Tin tức, tư vấn" href="/tin-tuc" more="Xem tất cả bài viết">
          <ArticleList articles={news.items} />
        </Section>
      )}
    </div>
  );
}

type SectionProps = {
  title: string;
  intro?: string;
  href?: string;
  more?: string;
  muted?: boolean;
  children: ReactNode;
};

function Section({ title, intro, href, more, muted = false, children }: SectionProps) {
  return (
    <section
      className={cn(
        "bg-surface py-14 sm:py-22",
        muted && "bg-surface-muted [&+&]:pt-0 sm:[&+&]:pt-0",
      )}
    >
      <div className="mx-auto max-w-6xl px-4">
        <div className="mb-8 flex flex-wrap items-end justify-between gap-x-8 gap-y-2">
          <div>
            <h2 className="display text-3xl sm:text-4xl">{title}</h2>
            {intro && <p className="mt-2 text-ink-muted">{intro}</p>}
          </div>
          {href && (
            <Link href={href} className="link">
              {more}
            </Link>
          )}
        </div>
        {children}
      </div>
    </section>
  );
}
