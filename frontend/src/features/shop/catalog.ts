import "server-only";
import { notFound } from "next/navigation";
import { cache } from "react";
import { ApiError } from "@/lib/api-error";
import type { components } from "@/lib/api-types";
import { serverFetch } from "@/lib/server-api";

type Schemas = components["schemas"];
export type Category = Schemas["CategoryNode"];
export type Card = Schemas["ProductCard"];
export type Product = Schemas["ShopProduct"];
export type Filters = Schemas["CategoryFilters"];
export type Promotions = Schemas["CurrentPromotions"];
export type Comparison = Schemas["Comparison"];
export type Banner = Schemas["Banner"];
export type Article = Schemas["ArticleResponse"];
export type ArticleSummary = Schemas["ArticleSummary"];
type ArticlePage = Schemas["PageResponseArticleSummary"];
export type BuildTemplate = Schemas["BuildTemplate"];
export type CardPage = Schemas["PageResponseProductCard"];

export const SHOP_TAG = "shop";
const CACHED = { revalidate: 60, tags: [SHOP_TAG] };

async function orNotFound<T>(answer: Promise<T>): Promise<T> {
  try {
    return await answer;
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      notFound();
    }
    throw error;
  }
}

export const getShopInfo = () => serverFetch<Schemas["ShopInfo"]>("/shop-info", CACHED);

export const getPromotions = () => serverFetch<Promotions>("/promotions", CACHED);

export const getComparison = (ids: string[]) =>
  serverFetch<Comparison>(`/products/compare?${ids.map((id) => `ids=${id}`).join("&")}`, CACHED);

export const getCategories = cache(() => serverFetch<Category[]>("/categories", CACHED));

export const getCards = (query: string, cached: boolean) =>
  orNotFound(serverFetch<CardPage>(`/products?${query}`, cached ? CACHED : { revalidate: 0 }));

const ANY_BUDGET = 1_000_000_000;

export const getBestBuild = async (purpose: BuildTemplate["purpose"]) =>
  (
    await serverFetch<BuildTemplate[]>(
      `/builder/suggestions?purpose=${purpose}&budget=${ANY_BUDGET}`,
      CACHED,
    )
  ).at(0);

export const getCheapestPrice = async (category: string) =>
  (
    await serverFetch<CardPage>(`/products?category=${category}&sort=CHEAPEST&size=1`, CACHED)
  ).items.at(0)?.price;

export const getFilters = (category: string) =>
  orNotFound(serverFetch<Filters>(`/categories/${category}/filters`, CACHED));

export const getProduct = cache((slug: string) =>
  orNotFound(serverFetch<Product>(`/products/${slug}`, CACHED)),
);

export const getBanners = () => serverFetch<Banner[]>("/banners", CACHED);

export const getArticles = (page: number, size: number) =>
  serverFetch<ArticlePage>(`/articles?page=${page}&size=${size}`, CACHED);

export const getArticle = cache((slug: string) =>
  orNotFound(serverFetch<Article>(`/articles/${slug}`, CACHED)),
);
