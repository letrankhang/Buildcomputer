"use client";

import { keepPreviousData, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { formatDateTime } from "@/lib/format";
import { articlesKey, getArticles, remove } from "./api";

export function Articles() {
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const articles = useQuery({
    queryKey: [...articlesKey, "list", page],
    queryFn: () => getArticles(page),
    placeholderData: keepPreviousData,
  });
  return (
    <div className="max-w-3xl">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Bài viết</h1>
        <Button asChild size="sm">
          <Link href="/admin/bai-viet/moi">Viết bài mới</Link>
        </Button>
      </div>
      {articles.error && <LoadError error={articles.error} retry={() => void articles.refetch()} />}
      {articles.data?.total === 0 && <p className="mt-6">Chưa có bài viết nào.</p>}
      <ul className="mt-6">
        {articles.data?.items.map(({ id, title, published, updatedAt }) => (
          <li
            key={id}
            className="flex flex-wrap items-center justify-between gap-2 border-b border-line py-3"
          >
            <div className="min-w-0">
              <Link href={`/admin/bai-viet/${id}`} className="font-medium wrap-anywhere underline">
                {title}
              </Link>
              <p className="text-sm text-ink-muted">
                {published ? "Đã đăng" : "Bản nháp"}, sửa lúc {formatDateTime(updatedAt)}
              </p>
            </div>
            <ConfirmDelete
              name={title}
              onDelete={async () => {
                await remove("articles", id);
                await queryClient.invalidateQueries({ queryKey: articlesKey });
              }}
            />
          </li>
        ))}
      </ul>
      {articles.data && articles.data.total > 0 && (
        <Pagination
          page={page}
          size={articles.data.size}
          total={articles.data.total}
          onChange={setPage}
        />
      )}
    </div>
  );
}
