import type { Metadata } from "next";
import Link from "next/link";
import type { ReactNode } from "react";

export const metadata: Metadata = {
  title: "Quản trị",
  robots: { index: false, follow: false },
};

export default function AdminLayout({ children }: { children: ReactNode }) {
  return (
    <div className="min-h-dvh md:grid md:grid-cols-[15rem_1fr]">
      <aside className="border-b border-line bg-surface-muted p-4 md:border-r md:border-b-0">
        <p className="font-semibold">Buildcomputer</p>
        <nav aria-label="Quản trị" className="mt-3 md:mt-6">
          <Link href="/admin" className="block rounded-control px-3 py-2 hover:bg-line">
            Tổng quan
          </Link>
        </nav>
      </aside>
      <main className="min-w-0 p-4 md:p-8">{children}</main>
    </div>
  );
}
