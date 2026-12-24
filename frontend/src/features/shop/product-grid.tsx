import Image from "next/image";
import Link from "next/link";
import type { ReactNode } from "react";
import type { Card } from "./catalog";
import { AVAILABILITY } from "./labels";
import { Price } from "./price";

const EAGER = 2;

type ProductGridProps = { cards: Card[]; action?: (card: Card) => ReactNode };

export function ProductGrid({ cards, action }: ProductGridProps) {
  return (
    <ul data-grid className="grid grid-cols-2 gap-2 sm:grid-cols-3 sm:gap-5 xl:grid-cols-4">
      {cards.map((card, index) => {
        const saved = Math.floor((1 - card.price / card.listPrice) * 100);
        return (
          <li
            key={card.id}
            className="group relative flex min-w-0 flex-col rounded-panel bg-surface p-4 sm:p-6"
          >
            <div className="relative aspect-4/3">
              {card.imageUrl && (
                <Image
                  src={card.imageUrl}
                  alt=""
                  fill
                  sizes="(min-width: 80rem) 16rem, (min-width: 40rem) 30vw, 45vw"
                  loading={index < EAGER ? "eager" : "lazy"}
                  className="object-contain"
                />
              )}
            </div>
            {saved > 0 && <p className="mt-3 text-xs font-semibold text-launch">Giảm {saved}%</p>}
            <h3 className="mt-3 text-sm font-semibold wrap-anywhere">
              <Link
                href={`/san-pham/${card.slug}`}
                className="group-hover:underline after:absolute after:inset-0"
              >
                {card.name}
              </Link>
            </h3>
            {card.highlights.length > 0 && (
              <ul aria-label="Thông số chính" className="mt-2 text-xs text-ink-muted">
                {card.highlights.map((text) => (
                  <li key={text} className="wrap-anywhere">
                    {text}
                  </li>
                ))}
              </ul>
            )}
            <div className="mt-auto pt-3">
              <Price price={card.price} listPrice={card.listPrice} from={card.severalVariants} />
              <p className="text-sm text-ink-muted">{AVAILABILITY[card.availability]}</p>
              {action && <div className="relative z-10 mt-2">{action(card)}</div>}
            </div>
          </li>
        );
      })}
    </ul>
  );
}
