"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { showApiError } from "@/lib/form-error";
import type { Order } from "@/lib/orders";
import type { ShipRequest } from "./api";
import { shipSchema } from "./ship-schema";

type ShipOrderProps = { order: Order; onShip: (request: ShipRequest) => Promise<unknown> };

export function ShipOrder({ order, onShip }: ShipOrderProps) {
  const [open, setOpen] = useState(false);
  const again = order.status === "DELIVERY_FAILED";
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button>{again ? "Giao lại" : "Xuất kho và giao"}</Button>
      </DialogTrigger>
      <DialogContent
        title={`${again ? "Giao lại" : "Giao"} đơn ${order.code}`}
        description={
          again
            ? "Hàng vẫn ở đơn vị vận chuyển nên tồn kho không đổi."
            : "Hệ thống lập phiếu xuất và trừ tồn kho ngay."
        }
      >
        <ShipForm
          lines={again ? [] : order.lines}
          onShip={async (request) => {
            await onShip(request);
            setOpen(false);
          }}
        />
      </DialogContent>
    </Dialog>
  );
}

function ShipForm({ lines, onShip }: { lines: Order["lines"]; onShip: ShipOrderProps["onShip"] }) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(shipSchema),
    defaultValues: {
      carrier: "",
      trackingCode: "",
      lines: lines.map(({ variantId, quantity, warrantyMonths }) => ({
        variantId,
        needed: quantity,
        required: warrantyMonths > 0,
        serials: "",
      })),
    },
  });

  const submit = handleSubmit(async ({ lines: filled, ...values }) => {
    const serials = Object.fromEntries(filled.map((line) => [line.variantId, line.serials]));
    try {
      await onShip({ ...values, serials });
    } catch (error) {
      showApiError(error, setError, ["carrier", "trackingCode"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input label="Đơn vị vận chuyển" error={errors.carrier?.message} {...register("carrier")} />
      <Input
        label="Mã vận đơn"
        error={errors.trackingCode?.message}
        {...register("trackingCode")}
      />
      {lines.map(({ variantId, name, quantity, warrantyMonths }, index) => (
        <Textarea
          key={variantId}
          label={`Serial ${name} (${quantity} cái${warrantyMonths > 0 ? "" : ", không bắt buộc"})`}
          rows={Math.min(quantity, 4)}
          autoCapitalize="characters"
          error={errors.lines?.[index]?.serials?.message}
          {...register(`lines.${index}.serials`)}
        />
      ))}
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Xác nhận giao
      </Button>
    </form>
  );
}
