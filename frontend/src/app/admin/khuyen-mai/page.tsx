import type { Metadata } from "next";
import { Promotions } from "@/features/admin-promotion/promotions";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Khuyến mãi" };

export default function Page() {
  return (
    <RequirePermission name="promotion:write">
      <Promotions />
    </RequirePermission>
  );
}
