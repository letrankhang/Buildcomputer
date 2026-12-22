"use client";

import { useMutation } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { errorMessage } from "@/lib/form-error";
import { http } from "@/lib/http";

export function Unsubscribe({ token }: { token: string }) {
  const unsubscribe = useMutation({
    mutationFn: () => http.post("/marketing/unsubscribe", { token }),
  });
  if (unsubscribe.isSuccess) {
    return (
      <p role="status">Đã hủy. Bạn sẽ không nhận email khuyến mãi nữa, email đơn hàng vẫn gửi.</p>
    );
  }
  return (
    <div className="flex flex-col items-start gap-4">
      <p>Bạn muốn ngừng nhận email khuyến mãi của cửa hàng?</p>
      <FormAlert message={unsubscribe.error ? errorMessage(unsubscribe.error) : undefined} />
      <Button loading={unsubscribe.isPending} onClick={() => unsubscribe.mutate()}>
        Hủy nhận tin
      </Button>
    </div>
  );
}
