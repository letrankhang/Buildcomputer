import type { Metadata } from "next";
import { NewProduct } from "@/features/admin-products/product-form";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Thêm sản phẩm" };

export default function Page() {
  return (
    <RequirePermission name="product:write">
      <NewProduct />
    </RequirePermission>
  );
}
