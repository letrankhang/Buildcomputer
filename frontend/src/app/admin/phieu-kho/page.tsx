import type { Metadata } from "next";
import { Suspense } from "react";
import { DocumentList } from "@/features/admin-inventory/document-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Phiếu kho" };

export default function Page() {
  return (
    <RequirePermission name="stock:read">
      <Suspense>
        <DocumentList />
      </Suspense>
    </RequirePermission>
  );
}
