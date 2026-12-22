"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { cn } from "@/lib/utils";
import { usePermissions } from "@/lib/session";
import { NoAccess } from "./no-access";

const SECTIONS = [
  { href: "/admin/bao-cao", label: "Báo cáo", permission: "report:view" },
  { href: "/admin/don-hang", label: "Đơn hàng", permission: "order:read" },
  { href: "/admin/lap-rap", label: "Lắp ráp", permission: "order:read" },
  { href: "/admin/hoa-don", label: "Hóa đơn", permission: "invoice:read" },
  { href: "/admin/san-pham", label: "Sản phẩm", permission: "product:write" },
  { href: "/admin/danh-muc", label: "Danh mục", permission: "product:write" },
  { href: "/admin/thuong-hieu", label: "Thương hiệu", permission: "product:write" },
  { href: "/admin/mau-cau-hinh", label: "Cấu hình mẫu", permission: "product:write" },
  { href: "/admin/khuyen-mai", label: "Khuyến mãi", permission: "promotion:write" },
  { href: "/admin/bai-viet", label: "Bài viết", permission: "content:write" },
  { href: "/admin/banner", label: "Banner", permission: "content:write" },
  { href: "/admin/email", label: "Email khuyến mãi", permission: "campaign:send" },
  { href: "/admin/lien-he", label: "Liên hệ", permission: "contact:manage" },
  { href: "/admin/bao-hanh", label: "Bảo hành", permission: "warranty:read" },
  { href: "/admin/danh-gia", label: "Đánh giá", permission: "review:moderate" },
  { href: "/admin/kho", label: "Tồn kho", permission: "stock:read" },
  { href: "/admin/phieu-kho", label: "Phiếu kho", permission: "stock:read" },
  { href: "/admin/nha-cung-cap", label: "Nhà cung cấp", permission: "supplier:write" },
  { href: "/admin/phi-giao-hang", label: "Phí giao hàng", permission: "shipping:write" },
  { href: "/admin/tai-khoan", label: "Tài khoản", permission: "user:manage" },
  { href: "/admin/cau-hinh", label: "Cấu hình", permission: "settings:write" },
  { href: "/admin/nhat-ky", label: "Nhật ký", permission: "audit:read" },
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

  const links = [
    { href: "/admin", label: "Tổng quan" },
    ...SECTIONS.filter(({ permission }) => permissions.includes(permission)),
  ];
  return (
    <div className="min-h-dvh md:grid md:grid-cols-[15rem_1fr]">
      <aside className="border-b border-line bg-surface-muted p-4 md:border-r md:border-b-0">
        <Link href="/" className="font-semibold">
          Buildcomputer
        </Link>
        <nav aria-label="Quản trị" className="mt-3 flex flex-wrap gap-1 md:mt-6 md:flex-col">
          {links.map(({ href, label }) => {
            const current = href === "/admin" ? pathname === href : pathname.startsWith(href);
            return (
              <Link
                key={href}
                href={href}
                aria-current={current ? "page" : undefined}
                className={cn(
                  "rounded-control px-3 py-2 hover:bg-line",
                  current && "bg-line font-medium",
                )}
              >
                {label}
              </Link>
            );
          })}
        </nav>
        <div className="mt-3 md:mt-6">{menu}</div>
      </aside>
      <main className="min-w-0 p-4 md:p-8">{children}</main>
    </div>
  );
}
