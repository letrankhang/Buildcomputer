import Link from "next/link";
import { Machine, type Slot } from "@/components/machine";
import { Button } from "@/components/ui/button";
import { formatMoney } from "@/lib/format";

export type PartKind = { slot: Slot; slug: string; name: string; from?: number };

const FULL = { CPU: 1, MAINBOARD: 1, RAM: 4, GPU: 1, STORAGE: 1, PSU: 1, CASE: 1, COOLER: 1 };

export function Hero({ parts }: { parts: PartKind[] }) {
  const links = Object.fromEntries(parts.map(({ slot, slug }) => [slot, `/${slug}`]));
  return (
    <section className="bench overflow-hidden bg-board text-on-board">
      <div className="mx-auto grid max-w-6xl items-center gap-x-12 gap-y-8 px-4 pt-10 lg:grid-cols-[1.15fr_1fr]">
        <div>
          <h1 className="display text-[clamp(2.5rem,6vw,4.5rem)]">
            Linh kiện, laptop và PC lắp theo ý bạn
          </h1>
          <p className="mt-5 max-w-[44ch] text-lg text-on-board-muted">
            Chọn từng món cho bộ máy của bạn. Món nào không vừa với món khác, trang báo ngay trước
            khi bạn mua.
          </p>
          <div className="mt-7 flex flex-wrap gap-3">
            <Button asChild variant="gold">
              <Link href="/build-pc">Chọn linh kiện</Link>
            </Button>
            <Button
              asChild
              variant="ghost"
              className="border border-on-board-muted text-on-board outline-on-board hover:bg-on-board/10"
            >
              <Link href="/laptop">Xem laptop</Link>
            </Button>
          </div>
        </div>
        <Machine
          parts={FULL}
          links={links as Record<Slot, string>}
          className="stage mx-auto w-full max-w-60 sm:max-w-xs lg:max-w-md"
        />
      </div>
      <nav aria-label="Linh kiện" className="mx-auto max-w-6xl px-4 pt-8 lg:pt-0">
        <Traces slots={parts.map(({ slot }) => slot)} />
        <ul className="grid grid-cols-4 gap-1.5 lg:grid-cols-8 lg:gap-2">
          {parts.map(({ slot, slug, name, from }) => (
            <li key={slot}>
              <Link
                href={`/${slug}`}
                data-pick={slot}
                className="flex h-full min-h-14 flex-col rounded-t-control bg-gold px-2 pt-2 pb-3 text-ink -outline-offset-4 outline-ink transition-colors hover:bg-gold-strong lg:px-3"
              >
                <span className="text-xs font-semibold sm:text-sm">{name}</span>
                {from !== undefined && (
                  <span className="hidden text-xs sm:block">từ {formatMoney(from)}</span>
                )}
              </Link>
            </li>
          ))}
        </ul>
      </nav>
    </section>
  );
}

function Traces({ slots }: { slots: Slot[] }) {
  return (
    <svg
      viewBox="0 0 800 110"
      preserveAspectRatio="none"
      aria-hidden
      className="hidden h-24 w-full lg:block"
    >
      {slots.map((slot, index) => {
        const start = 490 + index * 34;
        const end = 50 + index * 100;
        const bend = 14 + index * 9;
        const side = end < start ? -7 : 7;
        return (
          <path
            key={slot}
            data-trace={slot}
            d={`M${start} 0V${bend}l${side} 8H${end - side}l${side} 8V110`}
            fill="none"
            strokeWidth="2.5"
            vectorEffect="non-scaling-stroke"
          />
        );
      })}
    </svg>
  );
}
