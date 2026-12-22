import type { Metadata } from "next";
import { Builder } from "@/features/builder/builder";

export const metadata: Metadata = {
  title: "Build PC",
  description: "Chọn linh kiện, xem ngay tổng tiền, công suất và chỗ không tương thích.",
  alternates: { canonical: "/build-pc" },
};

export default function BuildPcPage() {
  return (
    <>
      <h1 className="text-3xl font-semibold">Build PC</h1>
      <p className="mt-2 text-ink-muted">
        Chọn linh kiện theo thứ tự bất kỳ. Mỗi lần đổi, cửa hàng kiểm tra tương thích và tính lại
        tiền.
      </p>
      <Builder />
    </>
  );
}
