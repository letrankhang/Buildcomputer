import type { Metadata } from "next";
import { BrandList } from "@/features/admin-catalog/brand-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Thương hiệu" };

export default function Page() {
  return (
    <RequirePermission name="product:write">
      <BrandList />
    </RequirePermission>
  );
}
