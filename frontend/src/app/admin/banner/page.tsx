import type { Metadata } from "next";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { AdminBanners } from "@/features/admin-content/banners";

export const metadata: Metadata = { title: "Banner trang chủ" };

export default function Page() {
  return (
    <RequirePermission name="content:write">
      <AdminBanners />
    </RequirePermission>
  );
}
