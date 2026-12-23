"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { showApiError } from "@/lib/form-error";
import type { Order } from "@/lib/orders";
import { type AdminOrder, carriersKey, getCarriers, type ShipRequest } from "./api";
import { SerialFields } from "./serial-fields";
import { BY_HAND, shipSchema, toLines } from "./ship-schema";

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

type Carriers = Awaited<ReturnType<typeof getCarriers>>;
type ShipFormProps = Omit<ShipOrderProps, "order">;

function ShipForm(props: ShipFormProps) {
  const carriers = useQuery({ queryKey: carriersKey, queryFn: getCarriers });
  return carriers.isPending ? (
    <p className="text-ink-muted">Đang tải…</p>
  ) : (
    <ShipFields carriers={carriers.data ?? []} {...props} />
  );
}

function ShipFields({ carriers, goods, onShip }: ShipFormProps & { carriers: Carriers }) {
  const {
    register,
    handleSubmit,
    setError,
    control,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(shipSchema),
    defaultValues: {
      provider: carriers[0]?.code ?? BY_HAND,
      carrier: "",
      trackingCode: "",
      lines: toLines(goods),
    },
  });

  const byHand = useWatch({ control, name: "provider" }) === BY_HAND;

  const submit = handleSubmit(async (request) => {
    try {
      await onShip(request);
    } catch (error) {
      showApiError(error, setError, ["carrier", "trackingCode"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      {carriers.length > 0 && (
        <Select label="Tạo vận đơn" {...register("provider")}>
          {carriers.map(({ code, name }) => (
            <option key={code} value={code}>
              Tự động qua {name}
            </option>
          ))}
          <option value={BY_HAND}>Nhập tay mã vận đơn</option>
        </Select>
      )}
      {byHand && (
        <>
          <Input
            label="Đơn vị vận chuyển"
            error={errors.carrier?.message}
            {...register("carrier")}
          />
          <Input
            label="Mã vận đơn"
            error={errors.trackingCode?.message}
            {...register("trackingCode")}
          />
        </>
      )}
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
