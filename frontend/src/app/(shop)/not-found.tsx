import type { Metadata } from "next";
import Link from "next/link";
import { EmptyState } from "@/components/empty-state";
import { Button } from "@/components/ui/button";

export const metadata: Metadata = { title: "Không tìm thấy trang" };

export default function ShopNotFound() {
  return (
    <>
      <h1 className="display text-[2rem] sm:text-5xl">Không tìm thấy trang</h1>
      <EmptyState text="Đường dẫn có thể đã thay đổi hoặc sản phẩm không còn bán nữa.">
        <Button asChild>
          <Link href="/">Về trang chủ</Link>
        </Button>
        <Button asChild variant="secondary">
          <Link href="/linh-kien">Xem linh kiện</Link>
        </Button>
      </EmptyState>
    </>
  );
}
