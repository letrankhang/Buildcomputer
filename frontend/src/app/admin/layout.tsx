import type { Metadata } from "next";
import type { ReactNode } from "react";
import { AdminFrame } from "@/features/admin-shell/admin-frame";
import { AccountMenu } from "@/features/auth/account-menu";
import { RequireLogin } from "@/features/auth/require-login";

export const metadata: Metadata = {
  title: "Quản trị",
  robots: { index: false, follow: false },
};

export default function AdminLayout({ children }: { children: ReactNode }) {
  return (
    <RequireLogin>
      <AdminFrame menu={<AccountMenu inAdmin />}>{children}</AdminFrame>
    </RequireLogin>
  );
}
