import type { Metadata } from "next";
import { Heart, PackageCheck, ShieldCheck, Wrench } from "lucide-react";
import Link from "next/link";
import { AddressBook } from "@/features/account/address-book";
import { ProfileSection } from "@/features/account/profile-form";
import { RequireLogin } from "@/features/auth/require-login";
import { ConsentSection } from "@/features/marketing/consent";

export const metadata: Metadata = {
  title: "Tài khoản",
  robots: { index: false },
};

const PLACES = [
  { href: "/don-hang", name: "Đơn hàng của bạn", Icon: PackageCheck },
  { href: "/bao-hanh", name: "Bảo hành, đổi trả", Icon: ShieldCheck },
  { href: "/yeu-thich", name: "Sản phẩm yêu thích", Icon: Heart },
  { href: "/cau-hinh", name: "Cấu hình của bạn", Icon: Wrench },
];

export default function AccountPage() {
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">Tài khoản</h1>
      <div className="mt-8 flex flex-col gap-12">
        <RequireLogin>
          <ul className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {PLACES.map(({ href, name, Icon }) => (
              <li key={href}>
                <Link
                  href={href}
                  className="flex h-full items-center gap-3 rounded-panel bg-surface-muted p-4 font-medium hover:bg-line"
                >
                  <Icon aria-hidden className="size-5 shrink-0" />
                  {name}
                </Link>
              </li>
            ))}
          </ul>
          <ProfileSection />
          <AddressBook />
          <ConsentSection />
        </RequireLogin>
      </div>
    </>
  );
}
