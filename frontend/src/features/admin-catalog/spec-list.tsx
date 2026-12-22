"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { LoadError } from "@/components/ui/load-error";
import { categoriesKey, getCategories, getSpecs, remove, type Spec, specsKey } from "./api";
import { EditDialog } from "./edit-dialog";
import { SPEC_TYPES } from "./schema";
import { SpecForm } from "./spec-form";

export function SpecList({ categoryId }: { categoryId: number }) {
  const queryClient = useQueryClient();
  const specs = useQuery({
    queryKey: [...specsKey, categoryId],
    queryFn: () => getSpecs(categoryId),
  });
  const categories = useQuery({ queryKey: categoriesKey, queryFn: getCategories });
  const name = categories.data?.find(({ id }) => id === categoryId)?.name;

  return (
    <>
      <Link href="/admin/danh-muc" className="text-sm underline">
        Tất cả danh mục
      </Link>
      <div className="mt-2 flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Thông số{name && `: ${name}`}</h1>
        {specs.data && (
          <EditDialog
            title="Thêm thông số"
            description="Mã và kiểu không đổi được sau khi lưu."
            queryKey={specsKey}
          >
            {(onSaved) => <SpecForm categoryId={categoryId} onSaved={onSaved} />}
          </EditDialog>
        )}
      </div>
      {specs.error ? (
        <LoadError error={specs.error} retry={() => void specs.refetch()} />
      ) : !specs.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : specs.data.length === 0 ? (
        <p className="mt-6 text-ink-muted">Danh mục này chưa có thông số nào.</p>
      ) : (
        <ul className="mt-6 flex flex-col">
          {specs.data.map((spec) => (
            <li
              key={spec.id}
              className="flex flex-wrap items-start justify-between gap-2 border-b border-line py-3"
            >
              <SpecSummary spec={spec} />
              {spec.categoryId === categoryId ? (
                <span className="flex gap-2">
                  <EditDialog
                    title="Sửa thông số"
                    description={
                      spec.sharedOptions
                        ? "Danh sách giá trị dùng chung: sửa ở đây thì các danh mục linh kiện khác cũng đổi theo."
                        : `Mã: ${spec.code}`
                    }
                    editing={spec.label}
                    queryKey={specsKey}
                  >
                    {(onSaved) => (
                      <SpecForm categoryId={categoryId} spec={spec} onSaved={onSaved} />
                    )}
                  </EditDialog>
                  {!spec.builder && (
                    <ConfirmDelete
                      name={spec.label}
                      onDelete={async () => {
                        await remove("spec-definitions", spec.id);
                        await queryClient.invalidateQueries({ queryKey: specsKey });
                      }}
                    />
                  )}
                </span>
              ) : (
                <Link href={`/admin/danh-muc/${spec.categoryId}`} className="text-sm underline">
                  Sửa ở danh mục cha
                </Link>
              )}
            </li>
          ))}
        </ul>
      )}
    </>
  );
}

function SpecSummary({ spec }: { spec: Spec }) {
  const notes = [
    SPEC_TYPES[spec.type] + (spec.unit ? ` (${spec.unit})` : ""),
    spec.required && "bắt buộc",
    spec.requiredIfCode && "bắt buộc tùy loại",
    spec.filterable && "dùng để lọc",
    spec.builder && "PC Builder cần",
  ].filter(Boolean);
  return (
    <div className="min-w-0 flex-1 basis-60">
      <p className="font-medium">{spec.label}</p>
      <p className="text-sm text-ink-muted">{notes.join(", ")}</p>
      {spec.options.length > 0 && (
        <p className="mt-1 text-sm wrap-anywhere">{spec.options.join(", ")}</p>
      )}
    </div>
  );
}
