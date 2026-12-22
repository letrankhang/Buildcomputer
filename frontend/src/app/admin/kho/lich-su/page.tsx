import type { Metadata } from "next";
import { Suspense } from "react";
import { MovementList } from "@/features/admin-inventory/movement-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Lịch sử kho" };

export default function Page() {
  return (
    <RequirePermission name="stock:read">
      <Suspense>
        <MovementList />
      </Suspense>
    </RequirePermission>
  );
}
