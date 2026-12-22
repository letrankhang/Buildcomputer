import Link from "next/link";
import type { ReactNode } from "react";
import { AccountMenu } from "@/features/auth/account-menu";

export default function ShopLayout({ children }: { children: ReactNode }) {
  return (
    <div className="flex min-h-dvh flex-col">
      <a
        href="#noi-dung"
        className="sr-only focus:not-sr-only focus:absolute focus:top-2 focus:left-2 focus:z-50 focus:bg-surface focus:p-3"
      >
        Đến nội dung chính
      </a>
      <header className="border-b border-line">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4">
          <Link href="/" className="text-lg font-semibold">
            Buildcomputer
          </Link>
          <AccountMenu />
        </div>
      </header>
      <main id="noi-dung" className="mx-auto w-full max-w-6xl flex-1 px-4 py-12">
        {children}
      </main>
      <footer className="border-t border-line bg-surface-muted">
        <p className="mx-auto max-w-6xl px-4 py-6 text-sm text-ink-muted">
          Buildcomputer: máy tính, laptop và linh kiện
        </p>
      </footer>
    </div>
  );
}
