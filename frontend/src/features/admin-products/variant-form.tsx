"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, type UseFormRegister } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { showApiError } from "@/lib/form-error";
import { formatNumber, toLocalInput } from "@/lib/format";
import { createVariant, type Spec, updateVariant, type Variant } from "./api";
import { specInputs, variantSchema } from "./schema";

type VariantFormProps = {
  productId: number;
  specs: Spec[];
  variant?: Variant;
  template?: Variant;
  onSaved: () => void;
};

function initialValues(specs: Spec[], variant?: Variant, template?: Variant) {
  const listPrice = (variant ?? template)?.listPrice;
  return {
    sku: variant?.sku ?? "",
    name: variant?.name ?? "",
    listPrice: listPrice ? formatNumber(listPrice) : "",
    salePrice: variant?.salePrice ? formatNumber(variant.salePrice) : "",
    saleFrom: variant?.saleFrom ? toLocalInput(variant.saleFrom) : "",
    saleUntil: variant?.saleUntil ? toLocalInput(variant.saleUntil) : "",
    position: String(variant?.position ?? (template ? template.position + 1 : 1)),
    active: variant?.active ?? true,
    comingSoon: variant?.comingSoon ?? false,
    specs: specInputs(specs, (variant ?? template)?.specs),
  };
}

export type VariantValues = ReturnType<typeof initialValues>;

export function VariantForm({ productId, specs, variant, template, onSaved }: VariantFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(variantSchema(specs)),
    defaultValues: initialValues(specs, variant, template),
  });

  const submit = handleSubmit(async (values) => {
    try {
      if (variant) {
        await updateVariant(variant.id, { ...values, version: variant.version });
      } else {
        await createVariant(productId, values);
      }
      onSaved();
    } catch (error) {
      showApiError(error, setError, [
        "sku",
        "name",
        "listPrice",
        "salePrice",
        "saleFrom",
        "saleUntil",
        "position",
        ...specs.map(({ code }) => `specs.${code}` as const),
      ]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input
        label="Mã SKU"
        autoCapitalize="characters"
        error={errors.sku?.message}
        {...register("sku")}
      />
      <Input
        label="Tên biến thể, ví dụ 16GB/512GB"
        error={errors.name?.message}
        {...register("name")}
      />
      <Input
        label="Giá niêm yết (đồng)"
        inputMode="numeric"
        error={errors.listPrice?.message}
        {...register("listPrice")}
      />
      <fieldset className="flex flex-col gap-4 rounded-control border border-line p-3">
        <legend className="px-1 text-sm font-medium">Khuyến mãi, bỏ trống nếu không có</legend>
        <Input
          label="Giá khuyến mãi (đồng)"
          inputMode="numeric"
          error={errors.salePrice?.message}
          {...register("salePrice")}
        />
        <Input
          label="Bắt đầu"
          type="datetime-local"
          error={errors.saleFrom?.message}
          {...register("saleFrom")}
        />
        <Input
          label="Kết thúc"
          type="datetime-local"
          error={errors.saleUntil?.message}
          {...register("saleUntil")}
        />
      </fieldset>
      {specs.map((spec) => (
        <SpecField
          key={spec.code}
          spec={spec}
          register={register}
          error={errors.specs?.[spec.code]?.message}
        />
      ))}
      <Input
        label="Thứ tự"
        inputMode="numeric"
        error={errors.position?.message}
        {...register("position")}
      />
      <Checkbox label="Đang bán" {...register("active")} />
      <Checkbox label="Sắp về, hiện khi chưa có hàng" {...register("comingSoon")} />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Lưu biến thể
      </Button>
    </form>
  );
}

type SpecFieldProps = { spec: Spec; register: UseFormRegister<VariantValues>; error?: string };

function SpecField({ spec, register, error }: SpecFieldProps) {
  const field = register(`specs.${spec.code}`);
  const label =
    spec.label +
    (spec.unit ? ` (${spec.unit})` : "") +
    (spec.required || spec.requiredIfCode ? "" : ", không bắt buộc");
  if (spec.type === "MULTI_CHOICE") {
    return (
      <fieldset aria-invalid={error ? true : undefined}>
        <legend className="text-sm font-medium">{label}</legend>
        <div className="mt-1.5 flex flex-wrap gap-x-4 gap-y-2">
          {spec.options.map((option) => (
            <Checkbox key={option} label={option} value={option} {...field} />
          ))}
        </div>
        {error && <p className="mt-1.5 text-sm text-danger">{error}</p>}
      </fieldset>
    );
  }
  if (spec.type === "CHOICE" || spec.type === "BOOLEAN") {
    const options =
      spec.type === "BOOLEAN"
        ? [
            ["true", "Có"],
            ["false", "Không"],
          ]
        : spec.options.map((option) => [option, option]);
    return (
      <Select label={label} error={error} {...field}>
        <option value="">Chọn</option>
        {options.map(([value, text]) => (
          <option key={value} value={value}>
            {text}
          </option>
        ))}
      </Select>
    );
  }
  return (
    <Input
      label={label}
      inputMode={spec.type === "NUMBER" ? "decimal" : undefined}
      error={error}
      {...field}
    />
  );
}
