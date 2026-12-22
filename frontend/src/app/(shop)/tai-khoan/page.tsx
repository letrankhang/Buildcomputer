import type { Metadata } from "next";
import { AddressBook } from "@/features/account/address-book";
import { ProfileSection } from "@/features/account/profile-form";
import { RequireLogin } from "@/features/auth/require-login";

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
          <ProfileSection />
          <AddressBook />
        </RequireLogin>
      </div>
    </>
  );
}
