"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { showApiError } from "@/lib/form-error";
import { deleteSupplier, getSuppliers, saveSupplier, type Supplier, suppliersKey } from "./api";
import { supplierSchema } from "./schema";

export function SupplierList() {
  const queryClient = useQueryClient();
  const suppliers = useQuery({ queryKey: suppliersKey, queryFn: getSuppliers });
  if (suppliers.error) {
    return <LoadError error={suppliers.error} retry={() => void suppliers.refetch()} />;
  }
  if (!suppliers.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Nhà cung cấp</h1>
        <SupplierDialog />
      </div>
      {suppliers.data.length === 0 && (
        <p className="mt-6 text-ink-muted">
          Chưa có nhà cung cấp nào. Cần ít nhất một nhà cung cấp để lập phiếu nhập.
        </p>
      )}
      <ul className="mt-6 flex flex-col">
        {suppliers.data.map((supplier) => (
          <li
            key={supplier.id}
            className="flex flex-wrap items-center justify-between gap-2 border-b border-line py-3"
          >
            <div className="min-w-0 flex-1 basis-60 wrap-anywhere">
              <p className="font-medium">
                {supplier.name}
                {!supplier.active && (
                  <span className="font-normal text-ink-muted"> (ngừng dùng)</span>
                )}
              </p>
              <p className="text-sm text-ink-muted">
                {[supplier.phone, supplier.email, supplier.address].filter(Boolean).join(", ")}
              </p>
            </div>
            <span className="flex gap-2">
              <SupplierDialog supplier={supplier} />
              <ConfirmDelete
                name={supplier.name}
                onDelete={async () => {
                  await deleteSupplier(supplier.id);
                  await queryClient.invalidateQueries({ queryKey: suppliersKey });
                }}
              />
            </span>
          </li>
        ))}
      </ul>
    </>
  );
}

function SupplierDialog({ supplier }: { supplier?: Supplier }) {
  const [open, setOpen] = useState(false);
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        {supplier ? (
          <Button variant="secondary" size="sm" aria-label={`Sửa ${supplier.name}`}>
            Sửa
          </Button>
        ) : (
          <Button>Thêm nhà cung cấp</Button>
        )}
      </DialogTrigger>
      <DialogContent
        title={supplier ? "Sửa nhà cung cấp" : "Thêm nhà cung cấp"}
        description="Nhà cung cấp được chọn khi lập phiếu nhập."
      >
        <SupplierForm supplier={supplier} onSaved={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  );
}

function SupplierForm({ supplier, onSaved }: { supplier?: Supplier; onSaved: () => void }) {
  const queryClient = useQueryClient();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(supplierSchema),
    defaultValues: {
      name: supplier?.name ?? "",
      phone: supplier?.phone ?? "",
      email: supplier?.email ?? "",
      address: supplier?.address ?? "",
      note: supplier?.note ?? "",
      active: supplier?.active ?? true,
    },
  });
  const submit = handleSubmit(async (values) => {
    try {
      await saveSupplier(supplier?.id, values);
      void queryClient.invalidateQueries({ queryKey: suppliersKey });
      onSaved();
    } catch (error) {
      showApiError(error, setError, ["name", "phone", "email", "address", "note"]);
    }
  });
  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input label="Tên nhà cung cấp" error={errors.name?.message} {...register("name")} />
      <Input
        label="Số điện thoại"
        type="tel"
        error={errors.phone?.message}
        {...register("phone")}
      />
      <Input label="Email" type="email" error={errors.email?.message} {...register("email")} />
      <Input label="Địa chỉ" error={errors.address?.message} {...register("address")} />
      <Input label="Ghi chú" error={errors.note?.message} {...register("note")} />
      <Checkbox label="Đang dùng" {...register("active")} />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Lưu
      </Button>
    </form>
  );
}
