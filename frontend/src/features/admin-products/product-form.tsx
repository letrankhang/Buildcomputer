"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Select } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { toast } from "@/components/ui/toaster";
import { showApiError } from "@/lib/form-error";
import {
  brandsKey,
  categoriesKey,
  getBrands,
  getCategories,
  type Product,
  saveProduct,
} from "./api";
import { productSchema } from "./schema";

export function NewProduct() {
  const router = useRouter();
  return (
    <>
      <Link href="/admin/san-pham" className="text-sm underline">
        Tất cả sản phẩm
      </Link>
      <h1 className="mt-2 text-2xl font-semibold">Thêm sản phẩm</h1>
      <p className="mt-2 text-ink-muted">
        Lưu xong, bạn thêm biến thể kèm giá và thông số, rồi mới hiện sản phẩm trên website.
      </p>
      <ProductForm onSaved={({ id }) => router.push(`/admin/san-pham/${id}`)} />
    </>
  );
}

type ProductFormProps = { product?: Product; onSaved: (saved: Product) => void };

export function ProductForm({ product, onSaved }: ProductFormProps) {
  const categories = useQuery({ queryKey: categoriesKey, queryFn: getCategories });
  const brands = useQuery({ queryKey: brandsKey, queryFn: getBrands });
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(productSchema),
    defaultValues: {
      name: product?.name ?? "",
      slug: product?.slug ?? "",
      categoryId: String(product?.categoryId ?? ""),
      brandId: String(product?.brandId ?? ""),
      description: product?.description ?? "",
      warrantyMonths: String(product?.warrantyMonths ?? 12),
      warrantyPolicy: product?.warrantyPolicy ?? "",
      active: product?.active ?? false,
    },
  });

  const submit = handleSubmit(async (values) => {
    try {
      const saved = await saveProduct(product?.id, { ...values, version: product?.version });
      toast.success("Đã lưu sản phẩm");
      onSaved(saved);
    } catch (error) {
      showApiError(error, setError, [
        "name",
        "slug",
        "description",
        "warrantyMonths",
        "warrantyPolicy",
      ]);
    }
  });

  const loadError = categories.error ?? brands.error;
  if (loadError) {
    return (
      <LoadError
        error={loadError}
        retry={() => {
          void categories.refetch();
          void brands.refetch();
        }}
      />
    );
  }
  if (!categories.data || !brands.data) {
    return <p className="mt-6 text-ink-muted">Đang tải…</p>;
  }

  return (
    <form
      method="post"
      onSubmit={submit}
      noValidate
      aria-label="Thông tin sản phẩm"
      className="mt-6 flex max-w-2xl flex-col gap-4"
    >
      <Input label="Tên sản phẩm" error={errors.name?.message} {...register("name")} />
      <Input
        label="Đường dẫn (bỏ trống để tạo từ tên)"
        error={errors.slug?.message}
        {...register("slug")}
      />
      <Select label="Danh mục" error={errors.categoryId?.message} {...register("categoryId")}>
        <option value="">Chọn danh mục</option>
        {categories.data.map(({ id, name, parentId }) => (
          <option key={id} value={id}>
            {parentId ? `\u00a0\u00a0${name}` : name}
          </option>
        ))}
      </Select>
      <Select label="Thương hiệu" error={errors.brandId?.message} {...register("brandId")}>
        <option value="">Chọn thương hiệu</option>
        {brands.data.map(({ id, name }) => (
          <option key={id} value={id}>
            {name}
          </option>
        ))}
      </Select>
      <Textarea label="Mô tả" error={errors.description?.message} {...register("description")} />
      <Input
        label="Bảo hành (tháng)"
        inputMode="numeric"
        error={errors.warrantyMonths?.message}
        {...register("warrantyMonths")}
      />
      <Textarea
        label="Chính sách bảo hành"
        rows={3}
        error={errors.warrantyPolicy?.message}
        {...register("warrantyPolicy")}
      />
      {product && <Checkbox label="Hiện trên website" {...register("active")} />}
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting} className="self-start">
        Lưu sản phẩm
      </Button>
    </form>
  );
}
