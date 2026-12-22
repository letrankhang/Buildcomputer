"use client";

import { useQuery } from "@tanstack/react-query";
import dynamic from "next/dynamic";
import { LoadError } from "@/components/ui/load-error";
import { articlesKey, getArticle } from "./api";

const loading = () => <p className="text-ink-muted">Đang tải…</p>;

const ArticleForm = dynamic(() => import("./article-form").then((form) => form.ArticleForm), {
  ssr: false,
  loading,
});

export function ArticleEditor({ id }: { id: number }) {
  const article = useQuery({
    queryKey: [...articlesKey, "one", id],
    queryFn: () => getArticle(id),
    staleTime: 0,
    gcTime: 0,
    refetchOnWindowFocus: false,
  });
  if (article.error) {
    return <LoadError error={article.error} retry={() => void article.refetch()} />;
  }
  return article.data ? <ArticleForm article={article.data} /> : loading();
}

export const NewArticle = () => <ArticleForm />;
