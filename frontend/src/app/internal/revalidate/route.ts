import { createHash, timingSafeEqual } from "node:crypto";
import { revalidateTag } from "next/cache";
import { SHOP_TAG } from "@/features/shop/catalog";

const digest = (text: string) => createHash("sha256").update(text).digest();

export async function POST(request: Request): Promise<Response> {
  const secret = process.env.REVALIDATE_SECRET;
  const given = request.headers.get("X-Internal-Secret") ?? "";
  if (!secret || !timingSafeEqual(digest(given), digest(secret))) {
    return new Response(null, { status: 404 });
  }
  revalidateTag(SHOP_TAG, { expire: 0 });
  return new Response(null, { status: 204 });
}
