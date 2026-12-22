"use client";

import Link from "next/link";
import { MessagePage } from "@/components/message-page";
import { Button } from "@/components/ui/button";

type ErrorPageProps = { error: Error & { digest?: string }; reset: () => void };

export default function ErrorPage({ error, reset }: ErrorPageProps) {
  return (
    <MessagePage
      title="Có lỗi xảy ra"
      text="Vui lòng thử lại. Nếu vẫn lỗi, hãy quay lại sau ít phút."
    >
      <Button onClick={reset}>Thử lại</Button>
      <Button asChild variant="secondary">
        <Link href="/">Về trang chủ</Link>
      </Button>
      {error.digest && <p className="w-full text-sm text-ink-muted">Mã lỗi: {error.digest}</p>}
    </MessagePage>
  );
}
