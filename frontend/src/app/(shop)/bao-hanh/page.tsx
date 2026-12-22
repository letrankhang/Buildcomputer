import type { Metadata } from "next";
import { RequireLogin } from "@/features/auth/require-login";
import { TicketList } from "@/features/warranty/ticket-list";

export const metadata: Metadata = { title: "Bảo hành, đổi trả", robots: { index: false } };

export default function WarrantyPage() {
  return (
    <>
      <h1 className="text-3xl font-semibold">Bảo hành, đổi trả</h1>
      <div className="mt-6">
        <RequireLogin>
          <TicketList />
        </RequireLogin>
      </div>
    </>
  );
}
