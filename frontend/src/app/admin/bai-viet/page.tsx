import type { Metadata } from "next";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { Articles } from "@/features/admin-content/articles";

export const metadata: Metadata = { title: "Bài viết" };

export default function Page() {
  return (
    <RequirePermission name="content:write">
      <Articles />
    </RequirePermission>
  );
}
