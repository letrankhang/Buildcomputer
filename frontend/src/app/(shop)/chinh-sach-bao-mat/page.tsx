import type { Metadata } from "next";

export const metadata: Metadata = {
  title: "Chính sách bảo mật",
  robots: { index: false },
};

export default function PrivacyPolicyPage() {
  return (
    <section className="mx-auto max-w-2xl">
      <h1 className="display text-[2rem] sm:text-5xl">Chính sách bảo mật</h1>
      <p className="mt-6">Nội dung đang được cập nhật.</p>
    </section>
  );
}
