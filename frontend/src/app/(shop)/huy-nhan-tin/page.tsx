import type { Metadata } from "next";
import { Unsubscribe } from "@/features/marketing/unsubscribe";

export const metadata: Metadata = {
  title: "Hủy nhận tin",
  robots: { index: false },
  referrer: "no-referrer",
};

type PageProps = { searchParams: Promise<{ ma?: string | string[] }> };

export default async function UnsubscribePage({ searchParams }: PageProps) {
  const { ma } = await searchParams;
  const valid = typeof ma === "string" && /^[0-9a-f-]{36}$/.test(ma);
  return (
    <>
      <h1 className="mb-6 display text-[2rem] sm:text-5xl">Hủy nhận tin</h1>
      {valid ? (
        <Unsubscribe token={ma} />
      ) : (
        <p>
          Đường dẫn không đúng. Hãy mở lại đường dẫn trong email, hoặc đổi trong trang tài khoản.
        </p>
      )}
    </>
  );
}
