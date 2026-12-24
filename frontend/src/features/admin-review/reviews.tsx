"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { ReasonAction } from "@/components/ui/reason-action";
import { Select } from "@/components/ui/select";
import { toast } from "@/components/ui/toaster";
import { errorMessage } from "@/lib/form-error";
import { formatDateTime } from "@/lib/format";
import { REVIEW_STATUSES } from "@/lib/reviews";
import { usePermissions } from "@/lib/session";
import {
  type AdminReview,
  getReviews,
  moderate,
  type ReviewStatus,
  reply,
  reviewsKey,
} from "./api";

export function Reviews() {
  const [status, setStatus] = useState<ReviewStatus>("PENDING");
  const [page, setPage] = useState(0);
  const reviews = useQuery({
    queryKey: [...reviewsKey, status, page],
    queryFn: () => getReviews(status, page),
    placeholderData: keepPreviousData,
  });
  return (
    <>
      <h1 className="text-2xl font-semibold">Đánh giá</h1>
      <div className="mt-6 max-w-xs">
        <Select
          label="Trạng thái"
          value={status}
          onChange={(event) => {
            setStatus(event.target.value as ReviewStatus);
            setPage(0);
          }}
        >
          {Object.entries(REVIEW_STATUSES).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </Select>
      </div>
      {reviews.error && <LoadError error={reviews.error} retry={() => void reviews.refetch()} />}
      {reviews.data?.total === 0 && <p className="mt-6">Không có đánh giá nào.</p>}
      <ul className="mt-6 flex max-w-3xl flex-col gap-4">
        {reviews.data?.items.map((item) => (
          <li key={item.review.id} className="rounded-panel bg-surface-muted p-5 sm:p-7">
            <ReviewItem item={item} />
          </li>
        ))}
      </ul>
      {reviews.data && reviews.data.total > 0 && (
        <Pagination
          page={page}
          size={reviews.data.size}
          total={reviews.data.total}
          onChange={setPage}
        />
      )}
    </>
  );
}

function ReviewItem({ item }: { item: AdminReview }) {
  const { review, status, productName, productSlug, orderCode } = item;
  const permissions = usePermissions();
  const queryClient = useQueryClient();
  const refresh = () => queryClient.invalidateQueries({ queryKey: reviewsKey });
  const change = useMutation({
    mutationFn: (next: ReviewStatus) => moderate(review.id, next),
    onSuccess: async () => {
      await refresh();
      toast.success("Đã lưu trạng thái đánh giá");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
  return (
    <>
      <h2 className="font-semibold wrap-anywhere">
        <Link href={`/san-pham/${productSlug}`} className="underline">
          {productName}
        </Link>
      </h2>
      <p className="text-sm text-ink-muted">
        {review.author}, đơn {orderCode}, {formatDateTime(review.createdAt)}
      </p>
      <p className="mt-2 font-medium">{review.rating}/5 điểm</p>
      <p className="mt-1 whitespace-pre-line wrap-anywhere">{review.content}</p>
      {review.reply && (
        <p className="mt-2 whitespace-pre-line wrap-anywhere">
          <span className="font-medium">Đã trả lời:</span> {review.reply}
        </p>
      )}
      <div className="mt-3 flex flex-wrap gap-2">
        {permissions.includes("review:moderate") && status !== "APPROVED" && (
          <Button size="sm" loading={change.isPending} onClick={() => change.mutate("APPROVED")}>
            Duyệt
          </Button>
        )}
        {permissions.includes("review:moderate") && status !== "HIDDEN" && (
          <Button
            size="sm"
            variant="secondary"
            loading={change.isPending}
            onClick={() => change.mutate("HIDDEN")}
          >
            Ẩn
          </Button>
        )}
        {permissions.includes("review:reply") && (
          <ReasonAction
            trigger={{
              size: "sm",
              variant: "secondary",
              children: review.reply ? "Sửa trả lời" : "Trả lời",
            }}
            title="Trả lời đánh giá"
            description="Câu trả lời hiện công khai dưới đánh giá."
            label="Nội dung trả lời"
            confirm="Gửi trả lời"
            onConfirm={async (text) => {
              await reply(review.id, text);
              await refresh();
            }}
          />
        )}
      </div>
    </>
  );
}
