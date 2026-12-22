import type { Metadata } from "next";
import { RequirePermission } from "@/features/admin-shell/require-permission";
import { Contacts } from "@/features/admin-contact/contacts";

export const metadata: Metadata = { title: "Liên hệ của khách" };

export default function Page() {
  return (
    <RequirePermission name="contact:manage">
      <Contacts />
    </RequirePermission>
  );
}
