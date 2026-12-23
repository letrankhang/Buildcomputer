"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { Select } from "@/components/ui/select";
import { toast } from "@/components/ui/toaster";
import { errorMessage } from "@/lib/form-error";
import { usePermissions } from "@/lib/session";
import { getWarehouses, warehousesKey } from "@/lib/warehouses";
import { type AdminOrder, adminOrderKey, changeOrder, ticketKey } from "./api";
import { placesOf } from "./places";

export function WarehousePanel({ data }: { data: AdminOrder }) {
  const { order, goods } = data;
  const queryClient = useQueryClient();
  const permissions = usePermissions();
  const waiting =
    (order.status === "PENDING" || order.status === "PROCESSING") &&
    (order.assembly === undefined || order.assembly === "WAITING");
  const warehouses = useQuery({
    queryKey: warehousesKey,
    queryFn: getWarehouses,
    enabled: waiting && permissions.includes("stock:read"),
  });
  const choose = useMutation({
    mutationFn: (warehouseId: number) => changeOrder(order.code, "warehouse", { warehouseId }),
    onSuccess: (changed) => {
      queryClient.setQueryData(adminOrderKey(order.code), changed);
      void queryClient.invalidateQueries({ queryKey: ticketKey(order.code) });
      toast.success("Đã đổi kho xuất");
    },
  });

  if (!waiting || !warehouses.data || warehouses.data.length < 2) {
    return null;
  }
  const places = placesOf(goods);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    choose.mutate(Number(new FormData(event.currentTarget).get("warehouseId")));
  }

  return (
    <section
      aria-labelledby="kho-xuat"
      className="mt-6 max-w-2xl rounded-panel border border-line-strong p-4"
    >
      <h2 id="kho-xuat" className="text-xl font-semibold">
        Kho xuất
      </h2>
      {places.length === 1 ? (
        <p className="mt-1 wrap-anywhere">{places[0]?.warehouse} đang giữ đủ hàng của đơn này.</p>
      ) : (
        <>
          <p className="mt-1">Hàng đang giữ ở {places.length} kho. Chọn một kho trước khi giao.</p>
          <ul className="mt-2 text-sm text-ink-muted">
            {places.map(({ warehouseId, warehouse, goods: held }) => (
              <li key={warehouseId} className="wrap-anywhere">
                {warehouse}: {held.map(({ name, quantity }) => `${name} x ${quantity}`).join(", ")}
              </li>
            ))}
          </ul>
        </>
      )}
      {permissions.includes("stock:write") && (
        <form method="post" onSubmit={submit} className="mt-4 flex flex-wrap items-end gap-3">
          <div className="min-w-0 flex-1 basis-52">
            <Select
              key={places[0]?.warehouseId}
              label="Xuất từ kho"
              name="warehouseId"
              defaultValue={places[0]?.warehouseId}
            >
              {warehouses.data.map(({ id, name }) => (
                <option key={id} value={id}>
                  {name}
                </option>
              ))}
            </Select>
          </div>
          <Button type="submit" variant="secondary" loading={choose.isPending}>
            Chọn kho này
          </Button>
          <p className="w-full text-sm text-ink-muted">
            Món nào kho này thiếu thì hệ thống lập phiếu chuyển từ kho đang giữ. Mang hàng về trước
            khi đóng gói.
          </p>
        </form>
      )}
      <FormAlert message={choose.error ? errorMessage(choose.error) : undefined} />
    </section>
  );
}
