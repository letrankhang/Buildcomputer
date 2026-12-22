import type { Metadata } from "next";
import { ShippingRates } from "@/features/admin-shipping/shipping-rates";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Phí giao hàng" };

export default function Page() {
  return (
    <RequirePermission name="shipping:write">
      <ShippingRates />
    </RequirePermission>
  );
}
