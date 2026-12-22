import type { Metadata } from "next";
import { SettingsPage } from "@/features/admin-setting/settings";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Cấu hình cửa hàng" };

export default function Page() {
  return (
    <RequirePermission name="settings:write">
      <SettingsPage />
    </RequirePermission>
  );
}
