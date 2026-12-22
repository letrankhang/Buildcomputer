import type { Metadata } from "next";
import { Suspense } from "react";
import { StockList } from "@/features/admin-inventory/stock-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Tồn kho" };

export default function Page() {
  return (
    <RequirePermission name="stock:read">
      <Suspense>
        <StockList />
      </Suspense>
    </RequirePermission>
  );
}
