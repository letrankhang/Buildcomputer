import type { Metadata } from "next";
import { Suspense } from "react";
import { NewTransfer } from "@/features/admin-inventory/transfer-form";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Chuyển kho" };

export default function Page() {
  return (
    <RequirePermission name="stock:write">
      <Suspense>
        <NewTransfer />
      </Suspense>
    </RequirePermission>
  );
}
