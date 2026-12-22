import type { Metadata } from "next";
import { Suspense } from "react";
import { ProductList } from "@/features/admin-products/product-list";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Sản phẩm" };

export default function Page() {
  return (
    <RequirePermission name="product:write">
      <Suspense>
        <ProductList />
      </Suspense>
    </RequirePermission>
  );
}
