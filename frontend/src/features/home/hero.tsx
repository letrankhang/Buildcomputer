import Link from "next/link";
import { Machine, type Slot } from "@/components/machine";
import { Button } from "@/components/ui/button";
import { formatMoney } from "@/lib/format";

export type PartKind = { slot: Slot; slug: string; name: string; from?: number };

const FULL = { CPU: 1, MAINBOARD: 1, RAM: 4, GPU: 1, STORAGE: 1, PSU: 1, CASE: 1, COOLER: 1 };

export function Hero({ parts }: { parts: PartKind[] }) {
  const links = Object.fromEntries(parts.map(({ slot, slug }) => [slot, `/${slug}`]));
  return (
    <section className="bench overflow-hidden bg-surface">
      <div className="mx-auto max-w-6xl px-4 pt-10 text-center">
        <p className="text-xl font-semibold">Linh kiện, laptop và PC bộ</p>
        <h1 className="mt-3 display text-hero">PC lắp theo ý bạn</h1>
        <p className="mx-auto mt-4 max-w-[60ch] text-balance text-ink-muted">
          Chọn từng món cho bộ máy của bạn. Món nào không vừa với món khác, trang báo ngay trước khi
          bạn mua.
        </p>
        <div className="mt-6 flex flex-wrap justify-center gap-3">
          <Button asChild>
            <Link href="/build-pc">Chọn linh kiện</Link>
          </Button>
          <Button asChild variant="secondary">
            <Link href="/laptop">Xem laptop</Link>
          </Button>
        </div>
        <Machine
          parts={FULL}
          links={links as Record<Slot, string>}
          className="stage mx-auto mt-8 w-full max-w-md"
        />
      </div>
      <nav aria-label="Linh kiện" className="mx-auto max-w-6xl px-4 py-4">
        <ul className="grid grid-cols-2 gap-1 text-center sm:grid-cols-4 lg:grid-cols-8">
          {parts.map(({ slot, slug, name, from }) => (
            <li key={slot}>
              <Link
                href={`/${slug}`}
                data-pick={slot}
                className="flex h-full min-h-14 flex-col justify-center rounded-control px-1 py-2 hover:text-link"
              >
                <span className="font-medium">{name}</span>
                {from !== undefined && (
                  <span className="text-xs text-ink-muted">từ {formatMoney(from)}</span>
                )}
              </Link>
            </li>
          ))}
        </ul>
      </nav>
    </section>
  );
}
