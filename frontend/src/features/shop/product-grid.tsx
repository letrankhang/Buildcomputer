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
    <ul className="grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 xl:grid-cols-4">
      {cards.map((card, index) => (
        <li key={card.id} className="group relative flex min-w-0 flex-col">
          <div className="relative aspect-square overflow-hidden rounded-panel border border-line bg-surface">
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
          <h3 className="mt-3 text-sm font-medium wrap-anywhere">
            <Link
              href={`/san-pham/${card.slug}`}
              className="group-hover:underline after:absolute after:inset-0"
            >
              {card.name}
            </Link>
          </h3>
          <div className="mt-auto pt-2">
            <Price price={card.price} listPrice={card.listPrice} from={card.severalVariants} />
            <p className="text-sm text-ink-muted">{AVAILABILITY[card.availability]}</p>
            {action && <div className="relative z-10 mt-2">{action(card)}</div>}
          </div>
        </li>
      ))}
    </ul>
  );
}
