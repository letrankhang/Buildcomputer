import type { Metadata } from "next";
import Link from "next/link";
import { RegisterForm } from "@/features/auth/register-form";

export const metadata: Metadata = {
  title: "Đăng ký",
  robots: { index: false },
};

export default function RegisterPage() {
  return (
    <section className="mx-auto max-w-sm">
      <h1 className="display text-[2rem] sm:text-4xl">Đăng ký</h1>
      <RegisterForm />
      <p className="mt-6 text-sm">
        Đã có tài khoản?{" "}
        <Link href="/dang-nhap" className="underline">
          Đăng nhập
        </Link>
      </p>
    </section>
  );
}
