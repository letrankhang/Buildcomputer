import type { Metadata } from "next";
import { Suggestions } from "@/features/builder/suggestions";

export const metadata: Metadata = {
  title: "Gợi ý cấu hình PC",
  description: "Chọn nhu cầu và ngân sách để xem cấu hình PC còn hàng.",
  alternates: { canonical: "/goi-y-cau-hinh" },
};

export default function SuggestionsPage() {
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">Gợi ý cấu hình PC</h1>
      <Suggestions />
    </>
  );
}
