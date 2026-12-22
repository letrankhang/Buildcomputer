import type { Metadata } from "next";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { Templates } from "@/features/builder/templates";

export const metadata: Metadata = { title: "Cấu hình mẫu" };

export default function TemplatesPage() {
  return (
    <RequirePermission name="product:write">
      <Templates />
    </RequirePermission>
  );
}
