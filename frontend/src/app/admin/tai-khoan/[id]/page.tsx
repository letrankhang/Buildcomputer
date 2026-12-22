import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { UserDetail } from "@/features/admin-users/user-detail";

export const metadata: Metadata = { title: "Tài khoản" };

export default async function AdminUserPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  return (
    <RequirePermission name="user:manage">
      <UserDetail id={Number(id)} />
    </RequirePermission>
  );
}
