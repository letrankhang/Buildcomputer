import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { ProductDetail } from "@/features/admin-products/product-detail";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Sửa sản phẩm" };

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  return (
    <RequirePermission name="product:write">
      <ProductDetail id={Number(id)} />
    </RequirePermission>
  );
}
