import type { Metadata } from "next";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { WarrantyTickets } from "@/features/admin-warranty/tickets";

export const metadata: Metadata = { title: "Bảo hành, đổi trả" };

export default function Page() {
  return (
    <RequirePermission name="warranty:read">
      <WarrantyTickets />
    </RequirePermission>
  );
}
