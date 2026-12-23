import { formatMoney } from "@/lib/format";

type PriceProps = { price: number; listPrice: number; from?: boolean };

export function Price({ price, listPrice, from = false }: PriceProps) {
  return (
    <p className="flex flex-wrap items-baseline gap-x-2">
      <span className="font-display text-[1.125em] font-semibold">
        {from && "Từ "}
        {formatMoney(price)}
      </span>
      {price < listPrice && (
        <del className="text-sm text-ink-muted">
          <span className="sr-only">Giá gốc </span>
          {formatMoney(listPrice)}
        </del>
      )}
    </p>
  );
}
