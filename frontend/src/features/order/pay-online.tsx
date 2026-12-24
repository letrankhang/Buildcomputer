"use client";

import { useMutation, useQuery } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { LoadError } from "@/components/ui/load-error";
import type { components } from "@/lib/api-types";
import { errorMessage } from "@/lib/form-error";
import { formatDateTime, formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import type { Order } from "@/lib/orders";

type Gateway = components["schemas"]["GatewayInfo"];
type Session = components["schemas"]["PaymentSession"];

export function PayOnline({ order, payBefore }: { order: Order; payBefore: string }) {
  const gateways = useQuery({
    queryKey: ["payment-gateways"],
    queryFn: async () => (await http.get<Gateway[]>("/payments/gateways")).data,
  });
  const pay = useMutation({
    mutationFn: async (provider: string) =>
      (await http.post<Session>(`/payments/${order.code}/session`, { provider })).data,
    onSuccess: ({ url }) => window.location.assign(url),
  });
  return (
    <section className="mt-6 rounded-panel border border-primary p-5 sm:p-7">
      <h2 className="text-xl font-semibold">Thanh toán {formatMoney(order.total)}</h2>
      <p className="mt-1">
        Vui lòng thanh toán trước {formatDateTime(payBefore)}. Sau thời gian này đơn tự hủy.
      </p>
      {gateways.error && <LoadError error={gateways.error} retry={() => void gateways.refetch()} />}
      <div className="mt-3 flex flex-wrap gap-2">
        {gateways.data?.map(({ code, name }) => (
          <Button
            key={code}
            loading={pay.isPending && pay.variables === code}
            disabled={pay.isPending || pay.isSuccess}
            onClick={() => pay.mutate(code)}
          >
            Trả qua {name}
          </Button>
        ))}
      </div>
      <FormAlert message={pay.error ? errorMessage(pay.error) : undefined} />
    </section>
  );
}
