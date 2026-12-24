import Link from "next/link";
import { Machine } from "@/components/machine";
import { Button } from "@/components/ui/button";
import type { Slot } from "@/components/machine";
import { formatMoney } from "@/lib/format";
import { buildPath } from "./build-url";
import { type BuildTemplate, PURPOSES } from "./purposes";

const MAIN_PARTS: Slot[] = ["CPU", "GPU", "RAM"];

export function BuildShowcase({ builds }: { builds: BuildTemplate[] }) {
  return (
    <ul className="grid grid-cols-[repeat(auto-fit,minmax(min(16rem,100%),1fr))] gap-5">
      {builds.map(({ id, name, purpose, check }) => (
        <li key={id} className="flex flex-col rounded-panel bg-surface-muted p-5 sm:p-7">
          <Machine
            parts={Object.fromEntries(check.items.map(({ slot, quantity }) => [slot, quantity]))}
            className="h-48 w-full"
          />
          <div className="mt-6 flex flex-1 flex-col">
            <h3 className="display text-2xl wrap-anywhere">{name}</h3>
            <p className="text-sm text-ink-muted">{PURPOSES[purpose]}</p>
            <ul aria-label="Linh kiện chính" className="mt-3 mb-4 text-sm">
              {check.items
                .filter(({ slot }) => MAIN_PARTS.includes(slot))
                .map((item) => (
                  <li
                    key={item.variantId}
                    className="border-t border-line py-1.5 wrap-anywhere last:border-b"
                  >
                    {item.name}
                  </li>
                ))}
            </ul>
            <p className="mt-auto text-2xl font-semibold">{formatMoney(check.total)}</p>
            <Button asChild variant="secondary" className="mt-4">
              <Link href={buildPath(check.items)}>Mở và chỉnh bộ này</Link>
            </Button>
          </div>
        </li>
      ))}
    </ul>
  );
}
