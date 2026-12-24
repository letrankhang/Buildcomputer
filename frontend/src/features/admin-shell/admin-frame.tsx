"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { Logo } from "@/components/logo";
import { cn } from "@/lib/utils";
import { usePermissions } from "@/lib/session";
import { NoAccess } from "./no-access";

const GROUPS = [
  {
    title: "Bán hàng",
    links: [
      { href: "/admin/don-hang", label: "Đơn hàng", permission: "order:read" },
      { href: "/admin/lap-rap", label: "Lắp ráp", permission: "order:read" },
      { href: "/admin/hoa-don", label: "Hóa đơn", permission: "invoice:read" },
      { href: "/admin/bao-hanh", label: "Bảo hành", permission: "warranty:read" },
      { href: "/admin/bao-cao", label: "Báo cáo", permission: "report:view" },
    ],
  },
  {
    title: "Sản phẩm",
    links: [
      { href: "/admin/san-pham", label: "Sản phẩm", permission: "product:write" },
      { href: "/admin/danh-muc", label: "Danh mục", permission: "product:write" },
      { href: "/admin/thuong-hieu", label: "Thương hiệu", permission: "product:write" },
      { href: "/admin/mau-cau-hinh", label: "Cấu hình mẫu", permission: "product:write" },
      { href: "/admin/khuyen-mai", label: "Khuyến mãi", permission: "promotion:write" },
    ],
  },
  {
    title: "Kho",
    links: [
      { href: "/admin/kho", label: "Tồn kho", permission: "stock:read" },
      { href: "/admin/phieu-kho", label: "Phiếu kho", permission: "stock:read" },
      { href: "/admin/dia-diem-kho", label: "Địa điểm kho", permission: "stock:read" },
      { href: "/admin/nha-cung-cap", label: "Nhà cung cấp", permission: "supplier:write" },
      { href: "/admin/phi-giao-hang", label: "Phí giao hàng", permission: "shipping:write" },
    ],
  },
  {
    title: "Khách và nội dung",
    links: [
      { href: "/admin/chat", label: "Chat", permission: "chat:reply" },
      { href: "/admin/lien-he", label: "Liên hệ", permission: "contact:manage" },
      { href: "/admin/danh-gia", label: "Đánh giá", permission: "review:moderate" },
      { href: "/admin/email", label: "Email khuyến mãi", permission: "campaign:send" },
      { href: "/admin/bai-viet", label: "Bài viết", permission: "content:write" },
      { href: "/admin/banner", label: "Banner", permission: "content:write" },
    ],
  },
  {
    title: "Hệ thống",
    links: [
      { href: "/admin/tai-khoan", label: "Tài khoản", permission: "user:manage" },
      { href: "/admin/cau-hinh", label: "Cấu hình", permission: "settings:write" },
      { href: "/admin/nhat-ky", label: "Nhật ký", permission: "audit:read" },
    ],
  },
];

export function AdminFrame({ menu, children }: { menu: ReactNode; children: ReactNode }) {
  const pathname = usePathname();
  const permissions = usePermissions();

  if (permissions.length === 0) {
    return (
      <main className="mx-auto max-w-lg p-8">
        <NoAccess />
      </main>
    );
  }

  const groups = [
    { title: "", links: [{ href: "/admin", label: "Tổng quan" }] },
    ...GROUPS.map(({ title, links }) => ({
      title,
      links: links.filter(({ permission }) => permissions.includes(permission)),
    })).filter(({ links }) => links.length > 0),
  ];
  return (
    <div className="min-h-dvh lg:grid lg:grid-cols-[15rem_1fr]">
      <a
        href="#noi-dung"
        className="sr-only focus:not-sr-only focus:absolute focus:top-2 focus:left-2 focus:z-50 focus:bg-surface focus:p-3"
      >
        Đến nội dung chính
      </a>
      <aside className="border-b border-control bg-surface-muted p-4 lg:sticky lg:top-0 lg:h-dvh lg:overflow-y-auto lg:border-r lg:border-b-0">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <Link href="/" className="flex">
            <Logo name="Buildcomputer" />
          </Link>
          <div className="lg:-mx-3">{menu}</div>
        </div>
        <details key={pathname} className="open-on-wide mt-3">
          <summary className="cursor-pointer rounded-control border border-line-strong bg-surface px-3.5 py-2.5 font-medium">
            Menu quản trị
          </summary>
          <nav aria-label="Quản trị" className="mt-3 grid gap-4 sm:grid-cols-3 lg:grid-cols-1">
            {groups.map(({ title, links }) => (
              <div key={title}>
                {title && <p className="px-3 pb-1 text-xs text-ink-muted">{title}</p>}
                <ul>
                  {links.map(({ href, label }) => {
                    const current =
                      href === "/admin" ? pathname === href : pathname.startsWith(href);
                    return (
                      <li key={href}>
                        <Link
                          href={href}
                          aria-current={current ? "page" : undefined}
                          className={cn(
                            "block rounded-control px-3 py-1.5 text-sm hover:bg-control",
                            current && "bg-surface font-semibold hover:bg-surface",
                          )}
                        >
                          {label}
                        </Link>
                      </li>
                    );
                  })}
                </ul>
              </div>
            ))}
          </nav>
        </details>
      </aside>
      <main id="noi-dung" className="min-w-0 p-4 lg:p-8">
        {children}
      </main>
    </div>
  );
}
