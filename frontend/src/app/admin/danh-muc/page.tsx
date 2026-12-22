import type { Metadata } from "next";
import { CategoryList } from "@/features/admin-catalog/category-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Danh mục" };

export default function Page() {
  return (
    <RequirePermission name="product:write">
      <CategoryList />
    </RequirePermission>
  );
}
