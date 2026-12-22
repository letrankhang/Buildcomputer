import type { Metadata } from "next";
import { TicketList } from "@/features/admin-order/ticket-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Phiếu lắp ráp" };

export default function TicketsPage() {
  return (
    <RequirePermission name="order:read">
      <TicketList />
    </RequirePermission>
  );
}
