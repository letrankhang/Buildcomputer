import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { RequireLogin } from "@/features/auth/require-login";
import { TicketView } from "@/features/warranty/ticket-view";

export const metadata: Metadata = { title: "Phiếu bảo hành, đổi trả", robots: { index: false } };

export default async function TicketPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,15}$/.test(id)) {
    notFound();
  }
  return (
    <RequireLogin>
      <TicketView id={Number(id)} />
    </RequireLogin>
  );
}
