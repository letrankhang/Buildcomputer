import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { WarrantyTicketDetail } from "@/features/admin-warranty/ticket-detail";

export const metadata: Metadata = { title: "Phiếu bảo hành, đổi trả" };

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,15}$/.test(id)) {
    notFound();
  }
  return (
    <RequirePermission name="warranty:read">
      <WarrantyTicketDetail id={Number(id)} />
    </RequirePermission>
  );
}
