import type { Metadata } from "next";
import type { ReactNode } from "react";
import { beVietnamPro } from "./fonts";
import "./globals.css";
import { Providers } from "./providers";

export const metadata: Metadata = {
  title: { default: "Buildcomputer", template: "%s | Buildcomputer" },
  description: "Máy tính, laptop, linh kiện và công cụ tự xây dựng cấu hình PC.",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="vi" className={beVietnamPro.variable}>
      <body>
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
