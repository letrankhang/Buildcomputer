import type { Metadata } from "next";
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
    </section>
  );
}
