"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { type FormEvent, useState } from "react";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { LoadError } from "@/components/ui/load-error";
import { Textarea } from "@/components/ui/textarea";
import { toast } from "@/components/ui/toaster";
import { errorMessage } from "@/lib/form-error";
import { getWaiting, type ReviewableItem, sendReview, waitingKey } from "./api";

const RATINGS = [1, 2, 3, 4, 5];

export function WaitingReviews({ code }: { code: string }) {
  const waiting = useQuery({ queryKey: waitingKey(code), queryFn: () => getWaiting(code) });
  if (waiting.error) {
    return <LoadError error={waiting.error} retry={() => void waiting.refetch()} />;
  }
  if (!waiting.data?.length) {
    return null;
  }
  return (
    <section aria-label="Đánh giá sản phẩm" className="mt-8 max-w-3xl">
      <h2 className="text-xl font-semibold">Đánh giá sản phẩm đã mua</h2>
      <p className="mt-1 text-ink-muted">
        Đánh giá hiện trên trang sản phẩm sau khi cửa hàng duyệt, tên của bạn được viết tắt.
      </p>
      <ul className="mt-3 flex flex-col gap-4">
        {waiting.data.map((item) => (
          <li key={item.itemId} className="rounded-panel bg-surface-muted p-5 sm:p-7">
            <ReviewForm item={item} code={code} />
          </li>
        ))}
      </ul>
    </section>
  );
}

function ReviewForm({ item, code }: { item: ReviewableItem; code: string }) {
  const queryClient = useQueryClient();
  const [missing, setMissing] = useState<{ rating: boolean; content: boolean }>();
  const send = useMutation({
    mutationFn: sendReview,
    onSuccess: async () => {
      toast.success("Đã gửi đánh giá, cảm ơn bạn");
      await queryClient.invalidateQueries({ queryKey: waitingKey(code) });
    },
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const rating = Number(form.get("rating"));
    const content = String(form.get("content")).trim();
    setMissing({ rating: !rating, content: !content });
    if (rating && content) {
      send.mutate({ itemId: item.itemId, rating, content });
    }
  }

  return (
    <form
      method="post"
      onSubmit={submit}
      noValidate
      aria-label={`Đánh giá ${item.name}`}
      className="flex flex-col gap-3"
    >
      <h3 className="font-medium wrap-anywhere">{item.name}</h3>
      <fieldset>
        <legend className="text-sm font-medium">Điểm, 5 là hài lòng nhất</legend>
        <div className="mt-1.5 flex flex-wrap gap-4">
          {RATINGS.map((rating) => (
            <label key={rating} className="flex min-h-9 items-center gap-2">
              <input type="radio" name="rating" value={rating} className="size-5 accent-primary" />
              {rating}
            </label>
          ))}
        </div>
        {missing?.rating && <p className="text-sm text-danger">Hãy chọn điểm</p>}
      </fieldset>
      <Textarea
        label="Nhận xét"
        name="content"
        rows={3}
        maxLength={2000}
        error={missing?.content ? "Hãy viết nhận xét" : undefined}
      />
      <FormAlert message={send.error ? errorMessage(send.error) : undefined} />
      <Button type="submit" className="self-start" loading={send.isPending}>
        Gửi đánh giá
      </Button>
    </form>
  );
}
