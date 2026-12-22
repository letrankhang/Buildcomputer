"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { showApiError } from "@/lib/form-error";
import type { Order } from "@/lib/orders";
import type { AdminOrder, ShipRequest } from "./api";
import { SerialFields } from "./serial-fields";
import { shipSchema, toLines, toSerials } from "./ship-schema";

type Goods = AdminOrder["goods"];
type ShipOrderProps = {
  order: Order;
  goods: Goods;
  onShip: (request: ShipRequest) => Promise<unknown>;
};

export function ShipOrder({ order, goods, onShip }: ShipOrderProps) {
  const [open, setOpen] = useState(false);
  const again = order.status === "DELIVERY_FAILED";
  const assembled = order.assembly !== undefined;
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button>{again ? "Giao lại" : assembled ? "Giao máy" : "Xuất kho và giao"}</Button>
      </DialogTrigger>
      <DialogContent
        title={`${again ? "Giao lại" : "Giao"} đơn ${order.code}`}
        description={
          again
            ? "Hàng vẫn ở đơn vị vận chuyển nên tồn kho không đổi."
            : assembled
              ? "Linh kiện đã xuất kho khi giao cho kỹ thuật viên."
              : "Hệ thống lập phiếu xuất và trừ tồn kho ngay."
        }
      >
        <ShipForm
          goods={again || assembled ? [] : goods}
          onShip={async (request) => {
            await onShip(request);
            setOpen(false);
          }}
        />
      </DialogContent>
    </Dialog>
  );
}

function ShipForm({ goods, onShip }: Omit<ShipOrderProps, "order">) {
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
      lines: toLines(goods),
    },
  });

  const submit = handleSubmit(async ({ lines: filled, ...values }) => {
    try {
      await onShip({ ...values, serials: toSerials(filled) });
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
      <SerialFields
        goods={goods}
        field={(index) => ({
          error: errors.lines?.[index]?.serials?.message,
          ...register(`lines.${index}.serials`),
        })}
      />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Xác nhận giao
      </Button>
    </form>
  );
}
