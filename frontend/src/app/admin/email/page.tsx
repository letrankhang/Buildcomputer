import type { Metadata } from "next";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { Campaigns } from "@/features/admin-campaign/campaigns";

export const metadata: Metadata = { title: "Email khuyến mãi" };

export default function Page() {
  return (
    <RequirePermission name="campaign:send">
      <Campaigns />
    </RequirePermission>
  );
}
