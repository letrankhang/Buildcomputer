import type { Metadata } from "next";
import { Suspense } from "react";
import { SupplierList } from "@/features/admin-inventory/supplier-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Nhà cung cấp" };

export default function Page() {
  return (
    <RequirePermission name="supplier:write">
      <Suspense>
        <SupplierList />
      </Suspense>
    </RequirePermission>
  );
}
