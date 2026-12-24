"use client";

import Image from "next/image";
import { type ReactNode, useState } from "react";
import { ChosenVariantProvider } from "@/lib/chosen-variant";
import { formatDateTime } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { Product } from "./catalog";
import { Countdown } from "./countdown";
import { AVAILABILITY } from "./labels";
import { Price } from "./price";

export function Gallery({ name, imageUrls }: { name: string; imageUrls: string[] }) {
  const [shown, setShown] = useState(0);
  const current = imageUrls[shown];
  return (
    <div>
      <div className="relative aspect-4/3 isolate overflow-hidden rounded-panel bg-surface-muted">
        {current ? (
          <Image
            src={current}
            alt={`${name}, ảnh ${shown + 1}`}
            fill
            sizes="(min-width: 64rem) 32rem, 100vw"
            loading="eager"
            fetchPriority="high"
            className="object-contain p-4 mix-blend-multiply"
          />
        ) : (
          <p className="flex h-full items-center justify-center text-ink-muted">Chưa có ảnh</p>
        )}
      </div>
      {imageUrls.length > 1 && (
        <ul className="mt-3 flex flex-wrap gap-2">
          {imageUrls.map((url, index) => (
            <li key={url}>
              <button
                type="button"
                aria-label={`Xem ảnh ${index + 1}`}
                aria-pressed={index === shown}
                onClick={() => setShown(index)}
                className="relative block size-16 overflow-hidden rounded-control border border-line aria-pressed:border-primary"
              >
                <Image src={url} alt="" fill sizes="4rem" className="object-contain" />
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

type VariantChoiceProps = { variants: Product["variants"]; action: ReactNode };

export function VariantChoice({ variants, action }: VariantChoiceProps) {
  const [chosen, setChosen] = useState(variants[0]?.id);
  const variant = variants.find(({ id }) => id === chosen) ?? variants[0];
  if (!variant) {
    return null;
  }
  return (
    <>
      {variants.length > 1 && (
        <fieldset className="mt-6">
          <legend className="font-medium">Phiên bản</legend>
          <div className="mt-2 flex flex-wrap gap-2">
            {variants.map(({ id, name, sku }) => (
              <label
                key={id}
                className={cn(
                  "cursor-pointer rounded-control border border-line-strong px-4 py-2 has-focus-visible:outline-2 has-focus-visible:outline-primary",
                  id === variant.id && "border-primary font-medium outline outline-primary",
                )}
              >
                <input
                  type="radio"
                  name="variant"
                  value={id}
                  checked={id === variant.id}
                  onChange={() => setChosen(id)}
                  className="sr-only"
                />
                {name || sku}
              </label>
            ))}
          </div>
        </fieldset>
      )}
      <div className="mt-6 text-2xl" aria-live="polite">
        <Price price={variant.price} listPrice={variant.listPrice} />
        <p className="mt-1 text-base">{AVAILABILITY[variant.availability]}</p>
      </div>
      {variant.saleUntil && (
        <p className="mt-1 text-sm text-ink-muted">
          {variant.flashLeft === undefined ? (
            `Giá khuyến mãi đến ${formatDateTime(variant.saleUntil)}`
          ) : (
            <>
              Flash Sale, còn {variant.flashLeft} sản phẩm giá này.{" "}
              <Countdown until={variant.saleUntil} />
            </>
          )}
        </p>
      )}
      <p className="mt-1 text-sm text-ink-muted">Mã sản phẩm: {variant.sku}</p>
      <ChosenVariantProvider
        value={{ id: variant.id, inStock: variant.availability === "IN_STOCK" }}
      >
        {action}
      </ChosenVariantProvider>
      {variant.specs.length > 0 && (
        <section className="mt-8">
          <h2 className="text-2xl font-semibold">Thông số kỹ thuật</h2>
          <dl className="mt-3">
            {variant.specs.map(({ label, value }) => (
              <div key={label} className="grid grid-cols-2 gap-4 border-b border-line py-2">
                <dt className="text-ink-muted">{label}</dt>
                <dd className="wrap-anywhere">{value}</dd>
              </div>
            ))}
          </dl>
        </section>
      )}
    </>
  );
}
