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
    <ul data-grid className="grid grid-cols-2 gap-2 sm:grid-cols-3 sm:gap-5 xl:grid-cols-4">
      {offers.map(({ product, until, left }) => (
        <li
          key={product.variantId}
          className="group relative flex min-w-0 flex-col rounded-panel bg-surface p-4 sm:p-6"
        >
          <Picture product={product} className="aspect-4/3" />
          <h3 className="mt-3 text-sm font-semibold wrap-anywhere">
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
    <li data-grid className="rounded-panel bg-surface p-5 sm:p-7">
      <h3 className="text-2xl font-semibold wrap-anywhere">{combo.name}</h3>
      <ul className="mt-3 flex flex-col gap-3">
        {combo.products.map((product) => (
          <li key={product.variantId} className="flex items-center gap-3">
            <Picture product={product} className="size-14 shrink-0" />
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
    <div className={`relative ${className}`}>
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
