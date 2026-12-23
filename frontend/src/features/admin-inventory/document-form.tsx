"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useFieldArray, useForm, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Select } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { toast } from "@/components/ui/toaster";
import { showApiError } from "@/lib/form-error";
import { formatNumber } from "@/lib/format";
import { getWarehouses, type Warehouse, warehousesKey } from "@/lib/warehouses";
import {
  documentKey,
  documentsKey,
  type DocumentType,
  getSuppliers,
  onHandAt,
  saveDocument,
  type StockDocument,
  suppliersKey,
} from "./api";
import { isNewType, TYPES } from "./labels";
import { documentSchema } from "./schema";
import { VariantPicker } from "./variant-picker";

const HELP: Record<DocumentType, string> = {
  RETURN: "",
  TRANSFER: "",
  RECEIPT: "Tồn kho chỉ tăng sau khi phiếu được duyệt.",
  ISSUE: "Hàng có bảo hành cần đủ serial thì mới duyệt được.",
  STOCKTAKE: "Nhập số đếm được. Khi duyệt, hệ thống cộng hoặc trừ phần chênh lệch.",
};

export function NewDocument() {
  const router = useRouter();
  const requested = useSearchParams().get("type");
  const type = isNewType(requested) ? requested : "RECEIPT";
  return (
    <>
      <Link href="/admin/phieu-kho" className="text-sm underline">
        Tất cả phiếu kho
      </Link>
      <h1 className="mt-2 text-2xl font-semibold">Lập {TYPES[type].toLowerCase()}</h1>
      <DocumentForm
        key={type}
        type={type}
        onSaved={({ id }) => router.push(`/admin/phieu-kho/${id}`)}
      />
    </>
  );
}

type DocumentFormProps = {
  type: DocumentType;
  document?: StockDocument;
  onSaved: (saved: StockDocument) => void;
};

export function DocumentForm(props: DocumentFormProps) {
  const warehouses = useQuery({ queryKey: warehousesKey, queryFn: getWarehouses });
  if (warehouses.error) {
    return <LoadError error={warehouses.error} retry={() => void warehouses.refetch()} />;
  }
  return warehouses.data ? (
    <DocumentFields warehouses={warehouses.data} {...props} />
  ) : (
    <p className="mt-6 text-ink-muted">Đang tải…</p>
  );
}

function DocumentFields({
  type,
  document,
  warehouses,
  onSaved,
}: DocumentFormProps & { warehouses: Warehouse[] }) {
  const queryClient = useQueryClient();
  const suppliers = useQuery({
    queryKey: suppliersKey,
    queryFn: getSuppliers,
    enabled: type === "RECEIPT",
  });
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(documentSchema(type)),
    defaultValues: {
      warehouseId: String(document?.warehouseId ?? warehouses[0]?.id),
      supplierId: String(document?.supplierId ?? ""),
      reason: document?.reason ?? "",
      lines: (document?.lines ?? []).map((line) => ({
        ...line,
        quantity: String(line.quantity),
        unitCost: line.unitCost === undefined ? "" : formatNumber(line.unitCost),
        serials: line.serials.join("\n"),
      })),
    },
  });
  const { fields, append, remove } = useFieldArray({ control, name: "lines" });
  const warehouseId = Number(useWatch({ control, name: "warehouseId" }));

  const submit = handleSubmit(async ({ lines, ...values }) => {
    try {
      const saved = await saveDocument(document?.id, {
        ...values,
        type,
        version: document?.version,
        lines: lines.map(({ variantId, quantity, unitCost, serials }) => ({
          variantId,
          quantity,
          unitCost,
          serials,
        })),
      });
      queryClient.setQueryData(documentKey(saved.id), saved);
      void queryClient.invalidateQueries({ queryKey: [...documentsKey, "list"] });
      toast.success("Đã lưu phiếu");
      onSaved(saved);
    } catch (error) {
      showApiError(error, setError, ["reason"]);
    }
  });

  if (suppliers.error) {
    return <LoadError error={suppliers.error} retry={() => void suppliers.refetch()} />;
  }
  if (type === "RECEIPT" && !suppliers.data) {
    return <p className="mt-6 text-ink-muted">Đang tải…</p>;
  }
  const usable = suppliers.data?.filter(({ id, active }) => active || id === document?.supplierId);

  return (
    <form method="post" onSubmit={submit} noValidate className="mt-4 flex max-w-2xl flex-col gap-4">
      <p className="text-ink-muted">{HELP[type]}</p>
      {warehouses.length > 1 && (
        <Select label="Kho" {...register("warehouseId")}>
          {warehouses.map(({ id, name }) => (
            <option key={id} value={id}>
              {name}
            </option>
          ))}
        </Select>
      )}
      {usable && (
        <Select label="Nhà cung cấp" error={errors.supplierId?.message} {...register("supplierId")}>
          <option value="">Chọn nhà cung cấp</option>
          {usable.map(({ id, name }) => (
            <option key={id} value={id}>
              {name}
            </option>
          ))}
        </Select>
      )}
      <Input
        label={
          type === "ISSUE" ? "Lý do xuất" : type === "STOCKTAKE" ? "Lý do chênh lệch" : "Ghi chú"
        }
        error={errors.reason?.message}
        {...register("reason")}
      />
      <VariantPicker
        warehouseId={warehouseId}
        onPick={(stock) => {
          if (!fields.some(({ variantId }) => variantId === stock.variantId)) {
            append({
              variantId: stock.variantId,
              sku: stock.sku,
              name: stock.name,
              warrantyMonths: stock.warrantyMonths,
              quantity: type === "STOCKTAKE" ? String(onHandAt(stock, warehouseId)) : "1",
              unitCost: "",
              serials: "",
            });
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
            <div className="mt-2 grid gap-3 sm:grid-cols-2">
              <Input
                label={type === "STOCKTAKE" ? "Số đếm được" : "Số lượng"}
                inputMode="numeric"
                error={errors.lines?.[index]?.quantity?.message}
                {...register(`lines.${index}.quantity`)}
              />
              {type === "RECEIPT" && (
                <Input
                  label="Giá nhập (đồng)"
                  inputMode="numeric"
                  error={errors.lines?.[index]?.unitCost?.message}
                  {...register(`lines.${index}.unitCost`)}
                />
              )}
            </div>
            {type === "ISSUE" && (
              <div className="mt-3">
                <Textarea
                  label={
                    field.warrantyMonths > 0 ? "Serial, mỗi dòng một số" : "Serial, không bắt buộc"
                  }
                  rows={3}
                  autoCapitalize="characters"
                  error={errors.lines?.[index]?.serials?.message}
                  {...register(`lines.${index}.serials`)}
                />
              </div>
            )}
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
