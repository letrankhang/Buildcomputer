import type { Metadata } from "next";
import Link from "next/link";
import { LoginForm } from "@/features/auth/login-form";

export const metadata: Metadata = {
  title: "Đăng nhập",
  robots: { index: false },
};

export default function LoginPage() {
  return (
    <section className="mx-auto max-w-sm">
      <h1 className="text-2xl font-semibold">Đăng nhập</h1>
      <LoginForm />
      <p className="mt-6 flex flex-wrap justify-between gap-2 text-sm">
        <Link href="/dang-ky" className="underline">
          Đăng ký tài khoản
        </Link>
        <Link href="/quen-mat-khau" className="underline">
          Quên mật khẩu?
        </Link>
      </p>
    </section>
  );
}
