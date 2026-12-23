import { ChevronRight } from "lucide-react";
import Link from "next/link";
import { Machine, PartPicture, type Slot } from "@/components/machine";
import { Button } from "@/components/ui/button";
import { formatMoney } from "@/lib/format";

export type PartKind = { slot: Slot; slug: string; name: string; from?: number };

const FULL = { CPU: 1, MAINBOARD: 1, RAM: 4, GPU: 1, STORAGE: 1, PSU: 1, CASE: 1, COOLER: 1 };

export function Hero({ parts }: { parts: PartKind[] }) {
  const links = Object.fromEntries(parts.map(({ slot, slug }) => [slot, `/${slug}`]));
  return (
    <section className="bench bg-surface-muted text-center">
      <div className="mx-auto max-w-5xl px-4 pt-14 lg:pt-16">
        <h1 className="display text-[clamp(2.75rem,9vw,5.5rem)]">Máy tính lắp theo ý bạn</h1>
        <p className="mx-auto mt-4 max-w-[38ch] text-xl text-balance text-ink-muted sm:text-2xl">
          Chọn từng linh kiện. Món nào không vừa, cửa hàng báo trước khi mua.
        </p>
        <div className="mt-6 flex flex-wrap items-center justify-center gap-x-7 gap-y-3">
          <Button asChild>
            <Link href="/build-pc">Chọn linh kiện</Link>
          </Button>
          <Link href="/laptop" className="link min-h-11">
            Xem laptop
            <ChevronRight aria-hidden className="size-4" />
          </Link>
        </div>
        <Machine
          parts={FULL}
          links={links as Record<Slot, string>}
          className="stage mx-auto mt-10 w-full max-w-xl"
        />
      </div>
      <nav aria-label="Linh kiện" className="mx-auto max-w-6xl py-12">
        <ul className="flex snap-x gap-2 overflow-x-auto px-4 pb-2 lg:grid lg:grid-cols-8">
          {parts.map(({ slot, slug, name, from }) => (
            <li key={slot} className="w-28 shrink-0 snap-start lg:w-auto">
              <Link
                href={`/${slug}`}
                data-pick={slot}
                className="flex h-full flex-col items-center rounded-panel px-1 py-3 -outline-offset-2 transition-colors hover:bg-surface"
              >
                <PartPicture slot={slot} className="h-14 w-20" />
                <span className="mt-3 text-sm font-medium">{name}</span>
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
