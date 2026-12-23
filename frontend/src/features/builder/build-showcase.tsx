import Link from "next/link";
import { Machine } from "@/components/machine";
import { Button } from "@/components/ui/button";
import type { Slot } from "@/components/machine";
import { formatMoney } from "@/lib/format";
import { cn } from "@/lib/utils";
import { buildPath } from "./build-url";
import { type BuildTemplate, PURPOSES } from "./purposes";

const MAIN_PARTS: Slot[] = ["CPU", "GPU", "RAM"];

export function BuildShowcase({ builds }: { builds: BuildTemplate[] }) {
  return (
    <ul className="grid gap-5 md:grid-cols-2">
      {builds.map(({ id, name, purpose, check }, index) => {
        const first = index === 0;
        return (
          <li
            key={id}
            className={cn(
              "flex flex-col items-center rounded-tile px-6 pt-12 text-center",
              first ? "bg-black text-surface" : "bg-surface-muted",
              first && builds.length % 2 === 1 && "md:col-span-2",
            )}
          >
            <h3 className="display text-3xl wrap-anywhere sm:text-4xl">{name}</h3>
            <p className="mt-2 text-lg">
              {PURPOSES[purpose]}, {formatMoney(check.total)}
            </p>
            <ul
              aria-label="Linh kiện chính"
              className={cn("mt-3 text-sm", first ? "text-surface/70" : "text-ink-muted")}
            >
              {check.items
                .filter(({ slot }) => MAIN_PARTS.includes(slot))
                .map((item) => (
                  <li key={item.variantId} className="wrap-anywhere">
                    {item.name}
                  </li>
                ))}
            </ul>
            <Button asChild className={cn("mt-6 mb-10", first && "outline-surface")}>
              <Link href={buildPath(check.items)}>Mở và chỉnh bộ này</Link>
            </Button>
            <Machine
              parts={Object.fromEntries(check.items.map(({ slot, quantity }) => [slot, quantity]))}
              className="mt-auto mb-10 w-full max-w-sm"
            />
          </li>
        );
      })}
    </ul>
  );
}
