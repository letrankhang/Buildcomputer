import type { Metadata } from "next";
import { BusinessReport } from "@/features/admin-report/business-report";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Báo cáo kinh doanh" };

export default function Page() {
  return (
    <RequirePermission name="report:view">
      <BusinessReport />
    </RequirePermission>
  );
}
