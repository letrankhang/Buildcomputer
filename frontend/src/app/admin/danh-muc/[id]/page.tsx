import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { SpecList } from "@/features/admin-catalog/spec-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Bộ thông số" };

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  return (
    <RequirePermission name="product:write">
      <SpecList categoryId={Number(id)} />
    </RequirePermission>
  );
}
