import type { Metadata } from "next";
import { Reviews } from "@/features/admin-review/reviews";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Đánh giá" };

export default function Page() {
  return (
    <RequirePermission name="review:moderate">
      <Reviews />
    </RequirePermission>
  );
}
