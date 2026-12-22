import Image from "next/image";
import Link from "next/link";
import type { ReactNode } from "react";
import { formatMoney } from "@/lib/format";
import type { Promotions } from "./catalog";
import { Countdown } from "./countdown";
import { Price } from "./price";

type PromotedProduct = Promotions["flashSale"][number]["product"];

export function FlashSale({ offers }: { offers: Promotions["flashSale"] }) {
  return (
    <ul className="grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 xl:grid-cols-4">
      {offers.map(({ product, until, left }) => (
        <li key={product.variantId} className="group relative flex min-w-0 flex-col">
          <Picture product={product} className="aspect-square rounded-panel" />
          <h3 className="mt-3 text-sm font-medium wrap-anywhere">
            <Link
              href={`/san-pham/${product.slug}`}
              className="group-hover:underline after:absolute after:inset-0"
            >
              {product.name}
            </Link>
          </h3>
          <div className="mt-auto pt-2">
            <Price price={product.price} listPrice={product.listPrice} />
            <p className="text-sm text-ink-muted">
              Còn {left} sản phẩm giá này
              <br />
              <Countdown until={until} />
            </p>
          </div>
        </li>
      ))}
    </ul>
  );
}

type ComboProps = { combo: Promotions["combos"][number]; action: ReactNode };

export function Combo({ combo, action }: ComboProps) {
  const full = combo.products.reduce((sum, { price, quantity }) => sum + price * quantity, 0);
  return (
    <li className="rounded-panel border border-line p-4">
      <h3 className="text-lg font-semibold wrap-anywhere">{combo.name}</h3>
      <ul className="mt-3 flex flex-col gap-3">
        {combo.products.map((product) => (
          <li key={product.variantId} className="flex items-center gap-3">
            <Picture product={product} className="size-14 shrink-0 rounded-control" />
            <Link href={`/san-pham/${product.slug}`} className="min-w-0 wrap-anywhere underline">
              {product.name}
              {product.quantity > 1 && ` x ${product.quantity}`}
            </Link>
          </li>
        ))}
      </ul>
      <div className="mt-4 text-lg">
        <Price price={full - combo.discount} listPrice={full} />
      </div>
      <p className="text-sm text-ink-muted">
        Giảm {formatMoney(combo.discount)} khi mua đủ bộ. <Countdown until={combo.until} />
      </p>
      <div className="mt-3">{action}</div>
    </li>
  );
}

function Picture({ product, className }: { product: PromotedProduct; className: string }) {
  return (
    <div className={`relative overflow-hidden border border-line bg-surface ${className}`}>
      {product.imageUrl && (
        <Image
          src={product.imageUrl}
          alt=""
          fill
          sizes="(min-width: 80rem) 16rem, (min-width: 40rem) 30vw, 45vw"
          className="object-contain"
        />
      )}
    </div>
  );
}
