import type { Metadata } from "next";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { NewArticle } from "@/features/admin-content/article-editor";

export const metadata: Metadata = { title: "Viết bài mới" };

export default function Page() {
  return (
    <RequirePermission name="content:write">
      <NewArticle />
    </RequirePermission>
  );
}
