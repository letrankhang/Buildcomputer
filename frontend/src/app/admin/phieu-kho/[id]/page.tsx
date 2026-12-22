import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { DocumentDetail } from "@/features/admin-inventory/document-detail";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Phiếu kho" };

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  return (
    <RequirePermission name="stock:read">
      <DocumentDetail id={Number(id)} />
    </RequirePermission>
  );
}
