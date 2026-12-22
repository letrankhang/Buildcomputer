import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";

type Schemas = components["schemas"];
export type Article = Schemas["AdminArticle"];
export type ArticleRequest = Schemas["ArticleRequest"];
export type Banner = Schemas["AdminBanner"];
export type BannerRequest = Schemas["BannerRequest"];
type ArticlePage = Schemas["PageResponseAdminArticle"];

export const articlesKey = ["admin", "articles"];
export const bannersKey = ["admin", "banners"];

export async function getArticles(page: number): Promise<ArticlePage> {
  return (await http.get<ArticlePage>("/admin/articles", { params: { page } })).data;
}

export async function getArticle(id: number): Promise<Article> {
  return (await http.get<Article>(`/admin/articles/${id}`)).data;
}

export async function saveArticle(id: number | undefined, body: ArticleRequest): Promise<Article> {
  return id === undefined
    ? (await http.post<Article>("/admin/articles", body)).data
    : (await http.put<Article>(`/admin/articles/${id}`, body)).data;
}

export async function getBanners(): Promise<Banner[]> {
  return (await http.get<Banner[]>("/admin/banners")).data;
}

export async function saveBanner(id: number | undefined, body: BannerRequest): Promise<number> {
  if (id === undefined) {
    return (await http.post<number>("/admin/banners", body)).data;
  }
  await http.put(`/admin/banners/${id}`, body);
  return id;
}

export async function remove(kind: "articles" | "banners", id: number): Promise<void> {
  await http.delete(`/admin/${kind}/${id}`);
}

export async function sendImage(path: string, file: File): Promise<void> {
  const body = new FormData();
  body.set("file", file);
  await http.put(`/admin/${path}`, body, { timeout: 60_000 });
}
