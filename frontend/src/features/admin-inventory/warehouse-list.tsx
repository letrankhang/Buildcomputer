"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { showApiError } from "@/lib/form-error";
import { usePermissions } from "@/lib/session";
import { getWarehouses, type Warehouse, warehousesKey } from "@/lib/warehouses";
import { saveWarehouse } from "./api";
import { warehouseSchema } from "./schema";

export function WarehouseList() {
  const mayChange = usePermissions().includes("stock:approve");
  const warehouses = useQuery({ queryKey: warehousesKey, queryFn: getWarehouses });
  if (warehouses.error) {
    return <LoadError error={warehouses.error} retry={() => void warehouses.refetch()} />;
  }
  if (!warehouses.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Địa điểm kho</h1>
        {mayChange && <WarehouseDialog />}
      </div>
      <ul className="mt-6 flex flex-col">
        {warehouses.data.map((warehouse) => (
          <li
            key={warehouse.id}
            className="flex flex-wrap items-center justify-between gap-2 border-b border-line py-3"
          >
            <div className="min-w-0 flex-1 basis-48 wrap-anywhere">
              <p className="font-medium">{warehouse.name}</p>
              {warehouse.address && <p className="text-sm text-ink-muted">{warehouse.address}</p>}
            </div>
            {mayChange && <WarehouseDialog warehouse={warehouse} />}
          </li>
        ))}
      </ul>
    </>
  );
}

function WarehouseDialog({ warehouse }: { warehouse?: Warehouse }) {
  const [open, setOpen] = useState(false);
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        {warehouse ? (
          <Button variant="secondary" size="sm" aria-label={`Sửa ${warehouse.name}`}>
            Sửa
          </Button>
        ) : (
          <Button>Thêm kho</Button>
        )}
      </DialogTrigger>
      <DialogContent
        title={warehouse ? "Sửa kho" : "Thêm kho"}
        description="Hàng ở mọi kho đều được bán trên trang cửa hàng."
      >
        <WarehouseForm warehouse={warehouse} onSaved={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  );
}

function WarehouseForm({ warehouse, onSaved }: { warehouse?: Warehouse; onSaved: () => void }) {
  const queryClient = useQueryClient();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(warehouseSchema),
    defaultValues: { name: warehouse?.name ?? "", address: warehouse?.address ?? "" },
  });
  const submit = handleSubmit(async (values) => {
    try {
      await saveWarehouse(warehouse?.id, values);
      void queryClient.invalidateQueries({ queryKey: warehousesKey });
      onSaved();
    } catch (error) {
      showApiError(error, setError, ["name", "address"]);
    }
  });
  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input label="Tên kho" error={errors.name?.message} {...register("name")} />
      <Input label="Địa chỉ" error={errors.address?.message} {...register("address")} />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Lưu
      </Button>
    </form>
  );
}
