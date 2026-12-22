import type { Metadata } from "next";
import Link from "next/link";
import { AddressBook } from "@/features/account/address-book";
import { ProfileSection } from "@/features/account/profile-form";
import { RequireLogin } from "@/features/auth/require-login";
import { ConsentSection } from "@/features/marketing/consent";

export const metadata: Metadata = {
  title: "Tài khoản",
  robots: { index: false },
};

export default function AccountPage() {
  return (
    <>
      <h1 className="text-2xl font-semibold">Tài khoản</h1>
      <div className="mt-8 flex flex-col gap-12">
        <RequireLogin>
          <Link href="/don-hang" className="w-fit underline">
            Đơn hàng của bạn
          </Link>
          <Link href="/bao-hanh" className="w-fit underline">
            Bảo hành, đổi trả
          </Link>
          <Link href="/yeu-thich" className="w-fit underline">
            Sản phẩm yêu thích
          </Link>
          <Link href="/cau-hinh" className="w-fit underline">
            Cấu hình của bạn
          </Link>
          <ProfileSection />
          <AddressBook />
          <ConsentSection />
        </RequireLogin>
      </div>
    </>
  );
}
