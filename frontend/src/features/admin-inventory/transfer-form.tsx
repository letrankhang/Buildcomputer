"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useFieldArray, useForm, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Select } from "@/components/ui/select";
import { toast } from "@/components/ui/toaster";
import { showApiError } from "@/lib/form-error";
import { getWarehouses, type Warehouse, warehousesKey } from "@/lib/warehouses";
import { documentKey, documentsKey, saveTransfer, type StockDocument } from "./api";
import { transferSchema } from "./schema";
import { VariantPicker } from "./variant-picker";

export function NewTransfer() {
  const router = useRouter();
  return (
    <>
      <Link href="/admin/phieu-kho" className="text-sm underline">
        Tất cả phiếu kho
      </Link>
      <h1 className="mt-2 text-2xl font-semibold">Chuyển kho</h1>
      <TransferForm onSaved={({ id }) => router.push(`/admin/phieu-kho/${id}`)} />
    </>
  );
}

type TransferFormProps = { document?: StockDocument; onSaved: (saved: StockDocument) => void };

export function TransferForm(props: TransferFormProps) {
  const warehouses = useQuery({ queryKey: warehousesKey, queryFn: getWarehouses });
  if (warehouses.error) {
    return <LoadError error={warehouses.error} retry={() => void warehouses.refetch()} />;
  }
  if (!warehouses.data) {
    return <p className="mt-6 text-ink-muted">Đang tải…</p>;
  }
  if (warehouses.data.length < 2) {
    return (
      <p className="mt-6">
        Cần ít nhất hai kho để chuyển hàng.{" "}
        <Link href="/admin/dia-diem-kho" className="underline">
          Xem địa điểm kho
        </Link>
      </p>
    );
  }
  return <TransferFields warehouses={warehouses.data} {...props} />;
}

function TransferFields({
  warehouses,
  document,
  onSaved,
}: TransferFormProps & { warehouses: Warehouse[] }) {
  const queryClient = useQueryClient();
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(transferSchema),
    defaultValues: {
      fromWarehouseId: String(document?.warehouseId ?? warehouses[0]?.id),
      toWarehouseId: String(document?.toWarehouseId ?? warehouses[1]?.id),
      reason: document?.reason ?? "",
      lines: (document?.lines ?? []).map(({ variantId, sku, name, quantity }) => ({
        variantId,
        sku,
        name,
        quantity: String(quantity),
      })),
    },
  });
  const { fields, append, remove } = useFieldArray({ control, name: "lines" });
  const from = Number(useWatch({ control, name: "fromWarehouseId" }));

  const submit = handleSubmit(async ({ lines, ...values }) => {
    try {
      const saved = await saveTransfer(document?.id, {
        ...values,
        version: document?.version,
        lines: lines.map(({ variantId, quantity }) => ({ variantId, quantity })),
      });
      queryClient.setQueryData(documentKey(saved.id), saved);
      void queryClient.invalidateQueries({ queryKey: [...documentsKey, "list"] });
      toast.success("Đã lưu phiếu");
      onSaved(saved);
    } catch (error) {
      showApiError(error, setError, ["reason"]);
    }
  });

  const choices = warehouses.map(({ id, name }) => (
    <option key={id} value={id}>
      {name}
    </option>
  ));
  return (
    <form method="post" onSubmit={submit} noValidate className="mt-4 flex max-w-2xl flex-col gap-4">
      <p className="text-ink-muted">
        Khi phiếu được duyệt, hàng rời kho chuyển và vào kho nhận cùng lúc. Hàng đang giữ cho đơn
        không chuyển được.
      </p>
      <div className="grid gap-4 sm:grid-cols-2">
        <Select label="Từ kho" {...register("fromWarehouseId")}>
          {choices}
        </Select>
        <Select
          label="Đến kho"
          error={errors.toWarehouseId?.message}
          {...register("toWarehouseId")}
        >
          {choices}
        </Select>
      </div>
      <Input label="Ghi chú" error={errors.reason?.message} {...register("reason")} />
      <VariantPicker
        warehouseId={from}
        onPick={({ variantId, sku, name }) => {
          if (!fields.some((field) => field.variantId === variantId)) {
            append({ variantId, sku, name, quantity: "1" });
          }
        }}
      />
      <FormAlert message={errors.lines?.message ?? errors.lines?.root?.message} />
      <ul className="flex flex-col gap-4">
        {fields.map((field, index) => (
          <li key={field.id} className="rounded-control border border-line p-3">
            <div className="flex items-start justify-between gap-2">
              <p className="wrap-anywhere">
                <span className="font-medium">{field.sku}</span> {field.name}
              </p>
              <Button
                type="button"
                variant="remove"
                size="sm"
                aria-label={`Bỏ ${field.sku}`}
                onClick={() => remove(index)}
              >
                Bỏ
              </Button>
            </div>
            <div className="mt-2 sm:max-w-60">
              <Input
                label="Số lượng"
                inputMode="numeric"
                error={errors.lines?.[index]?.quantity?.message}
                {...register(`lines.${index}.quantity`)}
              />
            </div>
          </li>
        ))}
      </ul>
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Lưu phiếu
      </Button>
    </form>
  );
}
