import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { ArticleEditor } from "@/features/admin-content/article-editor";

export const metadata: Metadata = { title: "Sửa bài viết" };

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,15}$/.test(id)) {
    notFound();
  }
  return (
    <RequirePermission name="content:write">
      <ArticleEditor id={Number(id)} />
    </RequirePermission>
  );
}
