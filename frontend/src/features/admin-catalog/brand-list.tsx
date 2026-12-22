"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { showApiError } from "@/lib/form-error";
import { type Brand, brandsKey, getBrands, remove, saveBrand } from "./api";
import { EditDialog } from "./edit-dialog";
import { brandSchema } from "./schema";

export function BrandList() {
  const queryClient = useQueryClient();
  const brands = useQuery({ queryKey: brandsKey, queryFn: getBrands });
  if (brands.error) {
    return <LoadError error={brands.error} retry={() => void brands.refetch()} />;
  }
  if (!brands.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Thương hiệu</h1>
        <BrandDialog />
      </div>
      {brands.data.length === 0 && (
        <p className="mt-6 text-ink-muted">
          Chưa có thương hiệu nào. Hãy thêm thương hiệu đầu tiên.
        </p>
      )}
      <ul className="mt-6 flex flex-col">
        {brands.data.map((brand) => (
          <li
            key={brand.id}
            className="flex flex-wrap items-center justify-between gap-2 border-b border-line py-3"
          >
            <span className="wrap-anywhere">
              <span className="font-medium">{brand.name}</span>
              {!brand.active && <span className="text-sm text-ink-muted"> đang ẩn</span>}
            </span>
            <span className="flex gap-2">
              <BrandDialog brand={brand} />
              <ConfirmDelete
                name={brand.name}
                onDelete={async () => {
                  await remove("brands", brand.id);
                  await queryClient.invalidateQueries({ queryKey: brandsKey });
                }}
              />
            </span>
          </li>
        ))}
      </ul>
    </>
  );
}

function BrandDialog({ brand }: { brand?: Brand }) {
  return (
    <EditDialog
      title={brand ? "Sửa thương hiệu" : "Thêm thương hiệu"}
      description="Khách lọc sản phẩm theo thương hiệu."
      editing={brand?.name}
      queryKey={brandsKey}
    >
      {(onSaved) => <BrandForm brand={brand} onSaved={onSaved} />}
    </EditDialog>
  );
}

function BrandForm({ brand, onSaved }: { brand?: Brand; onSaved: () => void }) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(brandSchema),
    defaultValues: {
      name: brand?.name ?? "",
      slug: brand?.slug ?? "",
      active: brand?.active ?? true,
    },
  });

  const submit = handleSubmit(async (values) => {
    try {
      await saveBrand(brand?.id, values);
      onSaved();
    } catch (error) {
      showApiError(error, setError, ["name", "slug"]);
    }
  });

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input label="Tên" error={errors.name?.message} {...register("name")} />
      <Input
        label="Đường dẫn (bỏ trống để tạo từ tên)"
        error={errors.slug?.message}
        {...register("slug")}
      />
      <Checkbox label="Hiện trên website" {...register("active")} />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Lưu
      </Button>
    </form>
  );
}
