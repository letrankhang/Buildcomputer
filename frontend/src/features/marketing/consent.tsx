"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Checkbox } from "@/components/ui/checkbox";
import { FormAlert } from "@/components/ui/form-alert";
import { LoadError } from "@/components/ui/load-error";
import { toast } from "@/components/ui/toaster";
import type { components } from "@/lib/api-types";
import { errorMessage } from "@/lib/form-error";
import { http } from "@/lib/http";

type Consent = components["schemas"]["MarketingConsent"];

const consentKey = ["marketing", "consent"];

export function ConsentSection() {
  const queryClient = useQueryClient();
  const consent = useQuery({
    queryKey: consentKey,
    queryFn: async () => (await http.get<Consent>("/marketing/consent")).data,
  });
  const choose = useMutation({
    mutationFn: (subscribed: boolean) => http.put("/marketing/consent", { subscribed }),
    onSuccess: (_, subscribed) => {
      queryClient.setQueryData<Consent>(consentKey, { subscribed });
      toast.success(subscribed ? "Đã đăng ký nhận tin" : "Đã hủy nhận tin");
    },
  });
  return (
    <section aria-labelledby="nhan-tin" className="max-w-md">
      <h2 id="nhan-tin" className="mb-4 text-lg font-semibold">
        Thông báo
      </h2>
      {consent.error ? (
        <LoadError error={consent.error} retry={() => void consent.refetch()} />
      ) : (
        <Checkbox
          label="Nhận email khuyến mãi"
          checked={consent.data?.subscribed ?? false}
          disabled={!consent.data || choose.isPending}
          onChange={(event) => choose.mutate(event.target.checked)}
        />
      )}
      <p className="mt-2 text-sm text-ink-muted">Email về đơn hàng và bảo hành luôn được gửi.</p>
      <FormAlert message={choose.error ? errorMessage(choose.error) : undefined} />
    </section>
  );
}
