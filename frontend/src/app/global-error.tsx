"use client";

import { MessagePage } from "@/components/message-page";
import { Button } from "@/components/ui/button";
import { inter } from "./fonts";
import "./globals.css";

export default function GlobalError({ retry }: { error: Error; retry: () => void }) {
  return (
    <html lang="vi" className={inter.variable}>
      <body>
        <title>Có lỗi xảy ra | Buildcomputer</title>
        <MessagePage title="Có lỗi xảy ra" text="Vui lòng thử lại hoặc quay lại sau ít phút.">
          <Button onClick={retry}>Thử lại</Button>
        </MessagePage>
      </body>
    </html>
  );
}
