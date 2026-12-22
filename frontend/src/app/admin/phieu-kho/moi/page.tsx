import type { Metadata } from "next";
import { Suspense } from "react";
import { NewDocument } from "@/features/admin-inventory/document-form";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Lập phiếu kho" };

export default function Page() {
  return (
    <RequirePermission name="stock:write">
      <Suspense>
        <NewDocument />
      </Suspense>
    </RequirePermission>
  );
}
