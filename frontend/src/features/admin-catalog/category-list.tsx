"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Select } from "@/components/ui/select";
import { showApiError } from "@/lib/form-error";
import { cn } from "@/lib/utils";
import { categoriesKey, type Category, getCategories, remove, saveCategory } from "./api";
import { EditDialog } from "./edit-dialog";
import { categorySchema } from "./schema";

export function CategoryList() {
  const queryClient = useQueryClient();
  const categories = useQuery({ queryKey: categoriesKey, queryFn: getCategories });
  if (categories.error) {
    return <LoadError error={categories.error} retry={() => void categories.refetch()} />;
  }
  if (!categories.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  const all = categories.data;
  const roots = all.filter(({ parentId }) => !parentId);
  const ordered = roots.flatMap((root) => [root, ...all.filter((c) => c.parentId === root.id)]);

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Danh mục</h1>
        <CategoryDialog roots={roots} />
      </div>
      <ul className="mt-6 flex flex-col">
        {ordered.map((category) => (
          <li
            key={category.id}
            className={cn(
              "flex flex-wrap items-center justify-between gap-2 border-b border-line py-3",
              category.parentId && "pl-6",
            )}
          >
            <span className="wrap-anywhere">
              <span className="font-medium">{category.name}</span>{" "}
              <span className="text-sm text-ink-muted">
                /{category.slug}
                {!category.active && ", đang ẩn"}
              </span>
            </span>
            <span className="flex flex-wrap gap-2">
              <Button asChild variant="secondary" size="sm">
                <Link
                  href={`/admin/danh-muc/${category.id}`}
                  aria-label={`Thông số của ${category.name}`}
                >
                  Thông số
                </Link>
              </Button>
              <CategoryDialog roots={roots} category={category} />
              {!category.builderSlot && (
                <ConfirmDelete
                  name={category.name}
                  onDelete={async () => {
                    await remove("categories", category.id);
                    await queryClient.invalidateQueries({ queryKey: categoriesKey });
                  }}
                />
              )}
            </span>
          </li>
        ))}
      </ul>
    </>
  );
}

function CategoryDialog({ roots, category }: { roots: Category[]; category?: Category }) {
  return (
    <EditDialog
      title={category ? "Sửa danh mục" : "Thêm danh mục"}
      description="Danh mục có tối đa hai cấp. Danh mục con dùng luôn thông số của danh mục cha."
      editing={category?.name}
      queryKey={categoriesKey}
    >
      {(onSaved) => <CategoryForm roots={roots} category={category} onSaved={onSaved} />}
    </EditDialog>
  );
}

type CategoryFormProps = { roots: Category[]; category?: Category; onSaved: () => void };

function CategoryForm({ roots, category, onSaved }: CategoryFormProps) {
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(categorySchema),
    defaultValues: {
      name: category?.name ?? "",
      slug: category?.slug ?? "",
      parentId: String(category?.parentId ?? ""),
      position: String(category?.position ?? 1),
      active: category?.active ?? true,
    },
  });

  const submit = handleSubmit(async (values) => {
    try {
      await saveCategory(category?.id, values);
      onSaved();
    } catch (error) {
      showApiError(error, setError, ["name", "slug", "position"]);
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
      <Select label="Thuộc danh mục" error={errors.parentId?.message} {...register("parentId")}>
        <option value="">Không, đây là cấp đầu</option>
        {roots
          .filter(({ id }) => id !== category?.id)
          .map(({ id, name }) => (
            <option key={id} value={id}>
              {name}
            </option>
          ))}
      </Select>
      <Input
        label="Thứ tự"
        inputMode="numeric"
        error={errors.position?.message}
        {...register("position")}
      />
      <Checkbox label="Hiện trên website" {...register("active")} />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Lưu
      </Button>
    </form>
  );
}
