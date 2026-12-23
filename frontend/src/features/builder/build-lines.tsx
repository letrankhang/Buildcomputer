import { formatMoney } from "@/lib/format";
import { SLOTS } from "./build-url";
import type { BuildCheck } from "./use-build";

export function BuildLines({ check }: { check: BuildCheck }) {
  return (
    <ul className="mt-2">
      {check.items.map(({ slot, variantId, name, price, quantity, inStock }) => (
        <li
          key={variantId}
          className="flex flex-wrap justify-between gap-x-4 border-b border-line py-2"
        >
          <span className="min-w-0 wrap-anywhere">
            {name.startsWith(SLOTS[slot].label) ? name : `${SLOTS[slot].label}: ${name}`}
            {quantity > 1 && ` × ${quantity}`}
            {!inStock && <span className="text-danger"> (không đủ hàng)</span>}
          </span>
          <span>{formatMoney(price * quantity)}</span>
        </li>
      ))}
    </ul>
  );
}
