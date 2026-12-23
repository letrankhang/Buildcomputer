"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { toast } from "@/components/ui/toaster";
import { errorMessage, showApiError } from "@/lib/form-error";
import { usePermissions } from "@/lib/session";
import { type AdminOrder, adminOrderKey, changeOrder } from "./api";
import { trackingSchema } from "./ship-schema";

export function ParcelPanel({ data }: { data: AdminOrder }) {
  const { order, shipmentFailure } = data;
  const queryClient = useQueryClient();
  const mayShip = usePermissions().includes("stock:write");
  const change = async (step: string, body?: unknown) =>
    queryClient.setQueryData(adminOrderKey(order.code), await changeOrder(order.code, step, body));
  const again = useMutation({
    mutationFn: () => change("parcel"),
    onError: (error) => toast.error(errorMessage(error)),
  });

  if (order.status !== "SHIPPING" || !order.shipment || order.shipment.trackingCode) {
    return null;
  }
  const { carrier } = order.shipment;
  return (
    <section
      aria-labelledby="van-don"
      className="mt-6 max-w-2xl rounded-panel border border-line-strong p-4"
    >
      <h2 id="van-don" className="text-xl font-semibold">
        Chưa có mã vận đơn
      </h2>
      <p role="status" className="mt-1 wrap-anywhere">
        {shipmentFailure
          ? `${carrier} chưa tạo được vận đơn: ${shipmentFailure}.`
          : `Đang chờ ${carrier} trả mã vận đơn…`}
      </p>
      {mayShip && shipmentFailure && (
        <>
          <Button
            variant="secondary"
            size="sm"
            className="mt-3"
            loading={again.isPending}
            onClick={() => again.mutate()}
          >
            Gửi lại cho hãng
          </Button>
          <TrackingForm carrier={carrier} onSave={(values) => change("tracking", values)} />
        </>
      )}
    </section>
  );
}

type TrackingFormProps = { carrier: string; onSave: (values: object) => Promise<unknown> };

function TrackingForm({ carrier, onSave }: TrackingFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(trackingSchema),
    defaultValues: { carrier, trackingCode: "" },
  });
  const submit = handleSubmit(async (values) => {
    try {
      await onSave(values);
    } catch (error) {
      showApiError(error, setError, ["carrier", "trackingCode"]);
    }
  });
  return (
    <form
      method="post"
      onSubmit={submit}
      noValidate
      aria-label="Nhập tay mã vận đơn"
      className="mt-4 flex flex-col gap-4 border-t border-line pt-4"
    >
      <Input label="Đơn vị vận chuyển" error={errors.carrier?.message} {...register("carrier")} />
      <Input
        label="Mã vận đơn"
        error={errors.trackingCode?.message}
        {...register("trackingCode")}
      />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Lưu mã vận đơn
      </Button>
    </form>
  );
}
