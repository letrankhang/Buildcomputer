import type { MetadataRoute } from "next";
import { connection } from "next/server";
import { siteUrl } from "@/lib/site";

export default async function robots(): Promise<MetadataRoute.Robots> {
  await connection();
  return {
    rules: {
      userAgent: "*",
      disallow: ["/admin", "/tai-khoan", "/gio-hang", "/dat-hang", "/don-hang"],
    },
    sitemap: siteUrl("/sitemap.xml"),
  };
}
