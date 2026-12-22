import type { Metadata } from "next";
import { Suspense } from "react";
import { InvoiceList } from "@/features/admin-invoice/invoice-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Hóa đơn điện tử" };

export default function Page() {
  return (
    <RequirePermission name="invoice:read">
      <Suspense>
        <InvoiceList />
      </Suspense>
    </RequirePermission>
  );
}
