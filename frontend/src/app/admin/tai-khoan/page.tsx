import type { Metadata } from "next";
import { Suspense } from "react";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { UserList } from "@/features/admin-users/user-list";

export const metadata: Metadata = { title: "Tài khoản" };

export default function AdminUsersPage() {
  return (
    <RequirePermission name="user:manage">
      <Suspense>
        <UserList />
      </Suspense>
    </RequirePermission>
  );
}
