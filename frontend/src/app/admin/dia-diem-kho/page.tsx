import type { Metadata } from "next";
import { Suspense } from "react";
import { WarehouseList } from "@/features/admin-inventory/warehouse-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Địa điểm kho" };

export default function Page() {
  return (
    <RequirePermission name="stock:read">
      <Suspense>
        <WarehouseList />
      </Suspense>
    </RequirePermission>
  );
}
