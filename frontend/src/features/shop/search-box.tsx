"use client";

import { useQuery } from "@tanstack/react-query";
import { Search } from "lucide-react";
import Link from "next/link";
import { type FocusEvent, type KeyboardEvent, useState } from "react";
import type { components } from "@/lib/api-types";
import { formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { useSettled } from "@/lib/use-settled";

type Card = components["schemas"]["ProductCard"];

async function suggest(q: string): Promise<Card[]> {
  return (await http.get<Card[]>("/search/suggestions", { params: { q } })).data;
}

export function SearchBox() {
  const [text, setText] = useState("");
  const [open, setOpen] = useState(false);
  const q = useSettled(text.trim(), 250);
  const suggestions = useQuery({
    queryKey: ["suggestions", q],
    queryFn: () => suggest(q),
    enabled: q.length >= 2,
  });
  const cards = open && text.trim().length >= 2 ? (suggestions.data ?? []) : [];

  function closeWhenLeft(event: FocusEvent<HTMLFormElement>) {
    if (!event.currentTarget.contains(event.relatedTarget)) {
      setOpen(false);
    }
  }

  // Why: the browser empties a search field on Escape; the first one only closes the list.
  function closeOnEscape(event: KeyboardEvent) {
    if (event.key === "Escape" && cards.length > 0) {
      event.preventDefault();
      setOpen(false);
    }
  }

  return (
    <form
      action="/tim-kiem"
      method="get"
      role="search"
      className="relative w-full"
      onFocus={() => setOpen(true)}
      onBlur={closeWhenLeft}
      onKeyDown={closeOnEscape}
    >
      <input
        type="search"
        name="q"
        aria-label="Tìm sản phẩm"
        placeholder="Tên hoặc mã sản phẩm"
        autoComplete="off"
        maxLength={100}
        value={text}
        onChange={(event) => {
          setText(event.target.value);
          setOpen(true);
        }}
        className="h-10 w-full rounded-control border border-line-strong bg-surface pr-3 pl-10 text-base placeholder:text-ink-muted"
      />
      <button
        type="submit"
        aria-label="Tìm"
        className="absolute top-0 left-0 grid h-full w-10 cursor-pointer place-items-center rounded-control -outline-offset-2"
      >
        <Search aria-hidden className="size-4" />
      </button>
      {cards.length > 0 && (
        <ul
          aria-label="Gợi ý"
          className="absolute top-full right-0 z-10 mt-2 w-full min-w-72 rounded-panel border border-line bg-surface p-1 shadow-lg"
        >
          {cards.map((card) => (
            <li key={card.id}>
              <Link
                href={`/san-pham/${card.slug}`}
                onClick={() => setOpen(false)}
                className="flex justify-between gap-4 rounded-control px-3 py-2 hover:bg-surface-muted"
              >
                <span className="min-w-0 wrap-anywhere">{card.name}</span>
                <span className="shrink-0">{formatMoney(card.price)}</span>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </form>
  );
}
