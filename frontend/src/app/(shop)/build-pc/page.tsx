import type { Metadata } from "next";
import Link from "next/link";
import { Builder } from "@/features/builder/builder";

export const metadata: Metadata = {
  title: "Build PC",
  description: "Chọn linh kiện, xem ngay tổng tiền, công suất và chỗ không tương thích.",
  alternates: { canonical: "/build-pc" },
};

export default function BuildPcPage() {
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">Build PC</h1>
      <p className="mt-2 text-ink-muted">
        Chọn linh kiện theo thứ tự bất kỳ. Mỗi lần đổi, cửa hàng kiểm tra tương thích và tính lại
        tiền. Chưa biết bắt đầu từ đâu?{" "}
        <Link href="/goi-y-cau-hinh" className="underline">
          Xem cấu hình gợi ý
        </Link>
      </p>
      <Builder />
    </>
  );
}
