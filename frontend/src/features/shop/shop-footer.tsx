import Link from "next/link";
import type { components } from "@/lib/api-types";

const GROUPS = [
  {
    title: "Mua hàng",
    links: [
      { href: "/build-pc", label: "Tự chọn linh kiện" },
      { href: "/goi-y-cau-hinh", label: "Tìm bộ máy theo ngân sách" },
      { href: "/don-hang", label: "Theo dõi đơn đã đặt" },
    ],
  },
  {
    title: "Hỗ trợ",
    links: [
      { href: "/lien-he", label: "Gửi câu hỏi cho cửa hàng" },
      { href: "/bao-hanh", label: "Phiếu bảo hành và đổi trả" },
      { href: "/chinh-sach-bao-mat", label: "Chính sách bảo mật" },
    ],
  },
];
const LINK = "inline-block py-1 underline-offset-4 hover:underline";

export function ShopFooter({ shop }: { shop?: components["schemas"]["ShopInfo"] }) {
  return (
    <footer className="border-t border-line bg-surface-muted text-sm text-ink-muted">
      <div className="mx-auto grid max-w-6xl gap-8 px-4 py-10 sm:grid-cols-[1.4fr_1fr_1fr]">
        <address className="flex flex-col items-start gap-1 not-italic">
          <span className="mb-2 text-lg font-semibold tracking-tight text-ink">
            {shop?.name ?? "Buildcomputer"}
          </span>
          {shop?.address && <span className="wrap-anywhere">{shop.address}</span>}
          {shop?.hotline && (
            <a href={`tel:${shop.hotline.replace(/[^\d+]/g, "")}`} className={LINK}>
              {shop.hotline}
            </a>
          )}
          {shop?.email && (
            <a href={`mailto:${shop.email}`} className={LINK}>
              {shop.email}
            </a>
          )}
        </address>
        {GROUPS.map(({ title, links }) => (
          <nav key={title} aria-label={title}>
            <h2 className="font-semibold text-ink">{title}</h2>
            <ul className="mt-2">
              {links.map(({ href, label }) => (
                <li key={href}>
                  <Link href={href} className={LINK}>
                    {label}
                  </Link>
                </li>
              ))}
            </ul>
          </nav>
        ))}
      </div>
    </footer>
  );
}
