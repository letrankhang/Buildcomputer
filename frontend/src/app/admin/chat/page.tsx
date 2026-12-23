import type { Metadata } from "next";
import { Chats } from "@/features/admin-chat/chats";
import { RequirePermission } from "@/features/admin-shell/require-permission";

export const metadata: Metadata = { title: "Chat với khách" };

export default function Page() {
  return (
    <RequirePermission name="chat:reply">
      <Chats />
    </RequirePermission>
  );
}
