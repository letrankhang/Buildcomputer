"use client";

import { MessagePage } from "@/components/message-page";
import { Button } from "@/components/ui/button";
import { beVietnamPro } from "./fonts";
import "./globals.css";

/** Replaces the root layout when that layout itself fails. */
export default function GlobalError({ retry }: { error: Error; retry: () => void }) {
  return (
    <html lang="vi" className={beVietnamPro.variable}>
      <body>
        <title>Có lỗi xảy ra | Buildcomputer</title>
        <MessagePage title="Có lỗi xảy ra" text="Vui lòng thử lại hoặc quay lại sau ít phút.">
          <Button onClick={retry}>Thử lại</Button>
        </MessagePage>
      </body>
    </html>
  );
}
