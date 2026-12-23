"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useFieldArray, useForm, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { showApiError } from "@/lib/form-error";
import { NO_ITEM, type Promotion, savePromotion, toValues } from "./api";
import { type Kind, promotionSchema } from "./schema";

type PromotionFormProps = { kind: Kind; promotion?: Promotion; onSaved: () => Promise<void> };

export function PromotionForm({ kind, promotion, onSaved }: PromotionFormProps) {
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(promotionSchema(kind)),
    defaultValues: toValues(promotion),
  });
  const items = useFieldArray({ control, name: "items" });
  const scope = useWatch({ control, name: "scope" });

  const submit = handleSubmit(async (body) => {
    try {
      await savePromotion(kind, promotion?.id, body);
      await onSaved();
    } catch (error) {
      showApiError(error, setError, ["code", "percent", "targets", "totalUses", "discount"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input label="Tên chương trình" error={errors.name?.message} {...register("name")} />
      <div className="grid gap-4 sm:grid-cols-2">
        <Input
          label="Bắt đầu"
          type="datetime-local"
          error={errors.startsAt?.message}
          {...register("startsAt")}
        />
        <Input
          label="Kết thúc"
          type="datetime-local"
          error={errors.endsAt?.message}
          {...register("endsAt")}
        />
      </div>
      {kind === "coupons" && (
        <>
          <Input
            label="Mã giảm giá"
            autoCapitalize="characters"
            error={errors.code?.message}
            {...register("code")}
          />
          <div className="grid gap-4 sm:grid-cols-2">
            <Input
              label="Giảm phần trăm"
              inputMode="numeric"
              error={errors.percent?.message}
              {...register("percent")}
            />
            <Input
              label="Hoặc giảm số tiền (đồng)"
              inputMode="numeric"
              error={errors.amount?.message}
              {...register("amount")}
            />
            <Input
              label="Giảm tối đa (đồng), không bắt buộc"
              inputMode="numeric"
              error={errors.maxDiscount?.message}
              {...register("maxDiscount")}
            />
            <Input
              label="Đơn tối thiểu (đồng), không bắt buộc"
              inputMode="numeric"
              error={errors.minOrder?.message}
              {...register("minOrder")}
            />
            <Input
              label="Tổng số lượt, không bắt buộc"
              inputMode="numeric"
              error={errors.totalUses?.message}
              {...register("totalUses")}
            />
            <Input
              label="Số lượt mỗi khách, không bắt buộc"
              inputMode="numeric"
              error={errors.usesPerCustomer?.message}
              {...register("usesPerCustomer")}
            />
          </div>
          <Select label="Áp dụng cho" {...register("scope")}>
            <option value="ORDER">Cả đơn hàng</option>
            <option value="PRODUCT">Một số sản phẩm</option>
            <option value="CATEGORY">Một số danh mục</option>
          </Select>
          {scope !== "ORDER" && (
            <Input
              label={
                scope === "PRODUCT"
                  ? "Mã SKU, cách nhau bằng dấu phẩy"
                  : "Đường dẫn danh mục, cách nhau bằng dấu phẩy, ví dụ cpu, mainboard"
              }
              error={errors.targets?.message}
              {...register("targets")}
            />
          )}
        </>
      )}
      {kind === "combos" && (
        <Input
          label="Giảm cho mỗi bộ (đồng)"
          inputMode="numeric"
          error={errors.discount?.message}
          {...register("discount")}
        />
      )}
      {kind !== "coupons" && (
        <>
          {items.fields.map((field, index) => (
            <fieldset key={field.id} className="rounded-control border border-line p-3">
              <legend className="px-1 text-sm font-medium">Sản phẩm {index + 1}</legend>
              <div className="grid gap-3 sm:grid-cols-2">
                <Input
                  label="Mã SKU"
                  error={errors.items?.[index]?.sku?.message}
                  {...register(`items.${index}.sku`)}
                />
                <Input
                  label="Số lượng"
                  inputMode="numeric"
                  error={errors.items?.[index]?.quantity?.message}
                  {...register(`items.${index}.quantity`)}
                />
                {kind === "flash-sales" && (
                  <Input
                    label="Giá Flash Sale (đồng)"
                    inputMode="numeric"
                    error={errors.items?.[index]?.price?.message}
                    {...register(`items.${index}.price`)}
                  />
                )}
              </div>
              {items.fields.length > 1 && (
                <Button
                  variant="remove"
                  size="sm"
                  className="mt-2"
                  aria-label={`Bỏ sản phẩm ${index + 1}`}
                  onClick={() => items.remove(index)}
                >
                  Bỏ
                </Button>
              )}
            </fieldset>
          ))}
          <Button
            variant="secondary"
            size="sm"
            className="self-start"
            onClick={() => items.append(NO_ITEM)}
          >
            Thêm sản phẩm
          </Button>
        </>
      )}
      <Checkbox label="Đang bật" {...register("active")} />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" className="self-start" loading={isSubmitting}>
        Lưu khuyến mãi
      </Button>
    </form>
  );
}
