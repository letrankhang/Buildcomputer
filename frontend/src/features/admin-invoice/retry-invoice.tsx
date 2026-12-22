"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { toast } from "@/components/ui/toaster";
import { errorMessage } from "@/lib/form-error";
import { usePermissions } from "@/lib/session";
import { invoicesKey, retryInvoice } from "./api";

export function RetryInvoice({ id }: { id: number }) {
  const queryClient = useQueryClient();
  const mayRetry = usePermissions().includes("invoice:retry");
  const retry = useMutation({
    mutationFn: () => retryInvoice(id),
    onSuccess: () => toast.success("Đã đưa vào hàng chờ gửi, kết quả có sau ít giây"),
    onSettled: () => queryClient.invalidateQueries({ queryKey: invoicesKey }),
  });
  if (!mayRetry) {
    return null;
  }
  return (
    <>
      <Button
        size="sm"
        variant="secondary"
        loading={retry.isPending}
        onClick={() => retry.mutate()}
      >
        Gửi lại
      </Button>
      <FormAlert message={retry.error ? errorMessage(retry.error) : undefined} />
    </>
  );
}
