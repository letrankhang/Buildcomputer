"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { showApiError } from "@/lib/form-error";
import { createSpec, type Spec, updateSpec } from "./api";
import { hasOptions, SPEC_TYPES, specSchema } from "./schema";

type SpecFormProps = { categoryId: number; spec?: Spec; onSaved: () => void };

export function SpecForm({ categoryId, spec, onSaved }: SpecFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    control,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(specSchema),
    defaultValues: {
      label: spec?.label ?? "",
      code: spec?.code ?? "",
      type: spec?.type ?? "NUMBER",
      unit: spec?.unit ?? "",
      options: spec?.options.join("\n") ?? "",
      required: spec?.required ?? false,
      filterable: spec?.filterable ?? false,
      position: String(spec?.position ?? 50),
    },
  });
  const type = useWatch({ control, name: "type" });

  const submit = handleSubmit(async ({ code, type, unit, options, ...values }) => {
    const details = {
      ...values,
      unit: unit || undefined,
      options: hasOptions(type) ? options : [],
    };
    try {
      if (spec) {
        await updateSpec(spec.id, details);
      } else {
        await createSpec({ categoryId, code, type, details });
      }
      onSaved();
    } catch (error) {
      showApiError(error, setError, ["label", "code", "unit", "options", "position"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input label="Tên thông số" error={errors.label?.message} {...register("label")} />
      {!spec && (
        <>
          <Input
            label="Mã, ví dụ ram_gb"
            error={errors.code?.message}
            autoCapitalize="none"
            {...register("code")}
          />
          <Select label="Kiểu" error={errors.type?.message} {...register("type")}>
            {Object.entries(SPEC_TYPES).map(([value, name]) => (
              <option key={value} value={value}>
                {name}
              </option>
            ))}
          </Select>
        </>
      )}
      {type === "NUMBER" && (
        <Input label="Đơn vị" error={errors.unit?.message} {...register("unit")} />
      )}
      {hasOptions(type) && (
        <Textarea
          label="Các giá trị, mỗi dòng một giá trị"
          error={errors.options?.message}
          {...register("options")}
        />
      )}
      <Input
        label="Thứ tự"
        inputMode="numeric"
        error={errors.position?.message}
        {...register("position")}
      />
      {spec?.builder ? (
        <p className="text-sm text-ink-muted">PC Builder cần thông số này nên luôn được giữ lại.</p>
      ) : (
        <Checkbox label="Bắt buộc nhập" {...register("required")} />
      )}
      {type !== "TEXT" && (
        <Checkbox label="Khách dùng để lọc sản phẩm" {...register("filterable")} />
      )}
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Lưu
      </Button>
    </form>
  );
}
