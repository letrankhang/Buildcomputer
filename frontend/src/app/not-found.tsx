import type { Metadata } from "next";
import Link from "next/link";
import { MessagePage } from "@/components/message-page";
import { Button } from "@/components/ui/button";

export const metadata: Metadata = { title: "Không tìm thấy trang" };

export default function NotFound() {
  return (
    <MessagePage
      title="Không tìm thấy trang"
      text="Đường dẫn có thể đã thay đổi hoặc trang không còn nữa."
    >
      <Button asChild>
        <Link href="/">Về trang chủ</Link>
      </Button>
    </MessagePage>
  );
}
