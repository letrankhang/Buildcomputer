import type { Metadata } from "next";
import { ChevronRight } from "lucide-react";
import Link from "next/link";
import { connection } from "next/server";
import type { ReactNode } from "react";
import { Laptop } from "@/components/laptop";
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
  const [categories, newest, { flashSale }, banners, news, shop, builds, parts] = await Promise.all(
    [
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
    ],
  );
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
      <div className="mx-auto flex max-w-6xl flex-col gap-28 px-4 py-28">
        <Banners banners={banners} />
        {flashSale.length > 0 && (
          <Section title="Flash Sale" href="/khuyen-mai" more="Xem tất cả khuyến mãi">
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
        {newest.items.length > 0 && (
          <Section title="Sản phẩm mới">
            <ProductGrid cards={newest.items} />
          </Section>
        )}
      </div>
      {laptops.length > 0 && (
        <section className="bg-black text-center text-surface">
          <div className="mx-auto max-w-5xl px-4 pt-24 pb-20">
            <h2 className="display text-[clamp(2.25rem,6vw,4rem)]">Laptop theo việc bạn làm</h2>
            <p className="mt-4 text-xl text-surface/70">
              Lọc tiếp theo RAM, màn hình, khối lượng và giá.
            </p>
            <ul className="mt-6 flex flex-wrap justify-center gap-x-8 gap-y-2">
              {laptops.map(({ id, name, slug }) => (
                <li key={id}>
                  <Link href={`/${slug}`} className="link text-link-on-dark outline-surface">
                    {name}
                    <ChevronRight aria-hidden className="size-4" />
                  </Link>
                </li>
              ))}
            </ul>
            <Laptop className="mx-auto mt-14 w-full max-w-3xl" />
          </div>
        </section>
      )}
      {news.items.length > 0 && (
        <div className="mx-auto max-w-6xl px-4 py-28">
          <Section title="Tin tức, tư vấn" href="/tin-tuc" more="Xem tất cả bài viết">
            <ArticleList articles={news.items} />
          </Section>
        </div>
      )}
    </div>
  );
}

type SectionProps = {
  title: string;
  intro?: string;
  href?: string;
  more?: string;
  children: ReactNode;
};

function Section({ title, intro, href, more, children }: SectionProps) {
  return (
    <section>
      <div className="mb-10 flex flex-wrap items-end justify-between gap-x-8 gap-y-3">
        <div className="max-w-[24em] text-3xl sm:text-5xl">
          <h2 className="display">{title}</h2>
          {intro && <p className="mt-3 text-xl text-ink-muted">{intro}</p>}
        </div>
        {href && (
          <Link href={href} className="link">
            {more}
            <ChevronRight aria-hidden className="size-4" />
          </Link>
        )}
      </div>
      {children}
    </section>
  );
}
