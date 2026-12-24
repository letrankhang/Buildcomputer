"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import type { components } from "@/lib/api-types";
import { formatDateTime } from "@/lib/format";
import { getReviews } from "./api";

type ReviewListProps = { slug: string; rating: components["schemas"]["Rating"] };

const average = (value: number) => value.toLocaleString("vi-VN", { minimumFractionDigits: 1 });

export function ReviewList({ slug, rating }: ReviewListProps) {
  return (
    <section aria-label="Đánh giá" className="mt-10 max-w-3xl">
      <h2 className="text-2xl font-semibold">Đánh giá của khách đã mua</h2>
      {rating.count === 0 ? (
        <p className="mt-3">
          Chưa có đánh giá. Khách mua sản phẩm này đánh giá được khi đơn hàng hoàn thành.
        </p>
      ) : (
        <>
          <p className="mt-3 font-medium">
            {average(rating.average)}/5, {rating.count} đánh giá
          </p>
          <Reviews slug={slug} />
        </>
      )}
    </section>
  );
}

function Reviews({ slug }: { slug: string }) {
  const [page, setPage] = useState(0);
  const reviews = useQuery({
    queryKey: ["reviews", "product", slug, page],
    queryFn: () => getReviews(slug, page),
    placeholderData: keepPreviousData,
  });
  if (reviews.error) {
    return <LoadError error={reviews.error} retry={() => void reviews.refetch()} />;
  }
  if (!reviews.data) {
    return <p className="mt-3 text-ink-muted">Đang tải…</p>;
  }
  const { items, size, total } = reviews.data;
  return (
    <>
      <ul className="mt-3">
        {items.map(({ id, author, rating, content, createdAt, reply }) => (
          <li key={id} className="border-t border-line py-4">
            <p>
              <span className="font-medium">{author}</span>, {rating}/5 điểm
            </p>
            <p className="text-sm text-ink-muted">{formatDateTime(createdAt)}</p>
            <p className="mt-2 whitespace-pre-line wrap-anywhere">{content}</p>
            {reply && (
              <p className="mt-3 border-l-2 border-line-strong pl-3 whitespace-pre-line wrap-anywhere">
                <span className="font-medium">Cửa hàng trả lời:</span> {reply}
              </p>
            )}
          </li>
        ))}
      </ul>
      {total > size && <Pagination page={page} size={size} total={total} onChange={setPage} />}
    </>
  );
}
