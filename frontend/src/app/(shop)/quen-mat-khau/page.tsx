import type { Metadata } from "next";
import { ForgotPasswordForm } from "@/features/auth/forgot-password-form";

export const metadata: Metadata = {
  title: "Quên mật khẩu",
  robots: { index: false },
};

export default function ForgotPasswordPage() {
  return (
    <section className="mx-auto max-w-sm">
      <h1 className="display text-[2rem] sm:text-4xl">Quên mật khẩu</h1>
      <ForgotPasswordForm />
    </section>
  );
}
