import type { Metadata } from "next";
import { connection } from "next/server";
import { ContactForm } from "@/features/contact/contact-form";
import { siteUrl } from "@/lib/site";

export async function generateMetadata(): Promise<Metadata> {
  await connection();
  return {
    title: "Liên hệ",
    description: "Gửi câu hỏi, góp ý cho cửa hàng.",
    alternates: { canonical: siteUrl("/lien-he") },
  };
}

export default function ContactPage() {
  return (
    <>
      <h1 className="text-3xl font-semibold">Liên hệ</h1>
      <p className="mt-2 mb-6">Bạn cần tư vấn hoặc muốn góp ý? Hãy gửi câu hỏi cho cửa hàng.</p>
      <ContactForm />
    </>
  );
}
