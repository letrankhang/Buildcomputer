import Link from "next/link";
import { Button } from "@/components/ui/button";

export default function ShopNotFound() {
  return (
    <section className="max-w-xl py-8">
      <h1 className="text-3xl font-semibold text-balance">Không tìm thấy trang</h1>
      <p className="mt-4 text-ink-muted">
        Đường dẫn có thể đã thay đổi hoặc sản phẩm không còn bán nữa.
      </p>
      <Button asChild className="mt-6">
        <Link href="/">Về trang chủ</Link>
      </Button>
    </section>
  );
}
