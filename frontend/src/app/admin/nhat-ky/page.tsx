import type { Metadata } from "next";
import { Suspense } from "react";
import { AuditList } from "@/features/admin-audit/audit-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Nhật ký" };

export default function AuditPage() {
  return (
    <RequirePermission name="audit:read">
      <Suspense>
        <AuditList />
      </Suspense>
    </RequirePermission>
  );
}
