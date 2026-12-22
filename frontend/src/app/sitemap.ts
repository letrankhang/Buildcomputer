import type { MetadataRoute } from "next";
import { connection } from "next/server";
import { type Card, getCards, getCategories } from "@/features/shop/catalog";
import { siteUrl } from "@/lib/site";

const SIZE = 100;
const LAST_PAGE = 400;

async function allCards(): Promise<Card[]> {
  const cards: Card[] = [];
  for (let page = 0; page < LAST_PAGE; page++) {
    const { items, total } = await getCards(`size=${SIZE}&page=${page}`, true);
    cards.push(...items);
    if (cards.length >= total || items.length === 0) {
      break;
    }
  }
  return cards;
}

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  await connection();
  const [categories, cards] = await Promise.all([getCategories(), allCards()]);
  const paths = [
    "/",
    "/build-pc",
    "/khuyen-mai",
    "/goi-y-cau-hinh",
    ...categories.flatMap((root) => [root, ...root.children]).map(({ slug }) => `/${slug}`),
    ...cards.map(({ slug }) => `/san-pham/${slug}`),
  ];
  return paths.map((path) => ({ url: siteUrl(path) }));
}
