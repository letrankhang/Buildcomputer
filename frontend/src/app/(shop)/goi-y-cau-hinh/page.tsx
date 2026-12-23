import type { Metadata } from "next";
import { Suggestions } from "@/features/builder/suggestions";

export const metadata: Metadata = {
  title: "Gợi ý cấu hình PC",
  description:
    "Nhập nhu cầu và ngân sách, cửa hàng ghép sẵn các bộ PC tương thích và còn hàng để bạn so sánh.",
  alternates: { canonical: "/goi-y-cau-hinh" },
};

export default function SuggestionsPage() {
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">Gợi ý cấu hình PC</h1>
      <p className="mt-3 max-w-2xl text-ink-muted">
        Cửa hàng ghép linh kiện còn hàng thành các bộ đã khớp với nhau, không vượt số tiền bạn nhập.
      </p>
      <Suggestions />
    </>
  );
}
