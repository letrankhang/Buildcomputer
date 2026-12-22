import type { Metadata } from "next";

export const metadata: Metadata = {
  title: "Chính sách bảo mật",
  robots: { index: false },
};

// Why: the owner supplies the policy before launch; registration asks people to accept it.
export default function PrivacyPolicyPage() {
  return (
    <section className="mx-auto max-w-2xl">
      <h1 className="text-2xl font-semibold">Chính sách bảo mật</h1>
      <p className="mt-6">Nội dung đang được cập nhật.</p>
    </section>
  );
}
