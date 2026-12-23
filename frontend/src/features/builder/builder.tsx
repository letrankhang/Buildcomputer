"use client";

import Image from "next/image";
import Link from "next/link";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent } from "@/components/ui/dialog";
import { LoadError } from "@/components/ui/load-error";
import type { components } from "@/lib/api-types";
import { formatMoney } from "@/lib/format";
import { BuildActions } from "./build-actions";
import { addPart, MAX_QUANTITY, setQuantity, type Slot, SLOT_NAMES, SLOTS } from "./build-url";
import { PartPicker } from "./part-picker";
import { Summary } from "./summary";
import { useBuild } from "./use-build";

type Line = components["schemas"]["BuildLine"];

export function Builder() {
  const { items, savedId, check, change } = useBuild();
  const [open, setOpen] = useState<{ slot: Slot; instead?: number }>();

  if (check.error) {
    return (
      <>
        <LoadError error={check.error} retry={() => void check.refetch()} />
        <Button variant="secondary" className="mt-3" onClick={() => change([])}>
          Dựng lại từ đầu
        </Button>
      </>
    );
  }
  if (!check.data) {
    return <p className="mt-6 text-ink-muted">Đang tải…</p>;
  }
  const lines = check.data.items;
  const kept = open?.instead ? setQuantity(items, open.instead, 0) : items;
  return (
    <div className="mt-6 grid gap-8 lg:grid-cols-[1fr_22rem]">
      <ul aria-label="Linh kiện" className="flex flex-col">
        {SLOT_NAMES.map((slot) => {
          const { label, optional, repeatable } = SLOTS[slot];
          const chosen = lines.filter((line) => line.slot === slot);
          const action = chosen.length === 0 ? "Chọn" : repeatable ? "Thêm" : "Đổi";
          return (
            <li key={slot} className="border-b border-line py-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h2 className="font-semibold">{label}</h2>
                <Button size="sm" variant="secondary" onClick={() => setOpen({ slot })}>
                  {action} {label}
                </Button>
              </div>
              {chosen.length === 0 && optional && (
                <p className="text-sm text-ink-muted">{optional}</p>
              )}
              {chosen.map((line) => (
                <ChosenPart
                  key={line.variantId}
                  line={line}
                  onReplace={() => setOpen({ slot, instead: line.variantId })}
                  onQuantity={(quantity) => change(setQuantity(items, line.variantId, quantity))}
                />
              ))}
            </li>
          );
        })}
      </ul>
      <Summary check={check.data} onChange={(slot) => setOpen({ slot })}>
        <BuildActions items={items} check={check.data} savedId={savedId} />
      </Summary>
      <Dialog open={open !== undefined} onOpenChange={() => setOpen(undefined)}>
        {open && (
          <DialogContent
            title={`Chọn ${SLOTS[open.slot].label}`}
            description="Chỉ hiện linh kiện hợp với các phần đã chọn."
          >
            <PartPicker
              slot={open.slot}
              items={kept}
              onPick={(variantId) => {
                change(addPart(kept, open.slot, variantId));
                setOpen(undefined);
              }}
            />
          </DialogContent>
        )}
      </Dialog>
    </div>
  );
}

type ChosenPartProps = {
  line: Line;
  onReplace: () => void;
  onQuantity: (quantity: number) => void;
};

function ChosenPart({ line, onReplace, onQuantity }: ChosenPartProps) {
  const { name, slug, imageUrl, price, quantity, slot } = line;
  return (
    <div className="mt-3 grid grid-cols-[4rem_1fr] gap-4">
      <div className="relative aspect-square overflow-hidden rounded-control border border-line">
        {imageUrl && <Image src={imageUrl} alt="" fill sizes="4rem" className="object-contain" />}
      </div>
      <div className="min-w-0">
        <div className="flex flex-wrap justify-between gap-x-4">
          <Link href={`/san-pham/${slug}`} className="wrap-anywhere hover:underline">
            {name}
          </Link>
          <span className="font-semibold">{formatMoney(price * quantity)}</span>
        </div>
        {!line.inStock && (
          <p className="mt-1 flex flex-wrap items-center gap-2 text-sm text-danger">
            Không đủ hàng
            <Button
              variant="secondary"
              size="sm"
              aria-label={`Xem món thay cho ${name}`}
              onClick={onReplace}
            >
              Xem món thay thế
            </Button>
          </p>
        )}
        <div className="mt-1 flex flex-wrap items-center gap-2">
          {SLOTS[slot].repeatable && (
            <>
              <Button
                variant="secondary"
                size="sm"
                aria-label={`Bớt một ${name}`}
                disabled={quantity <= 1}
                onClick={() => onQuantity(quantity - 1)}
              >
                −
              </Button>
              <output aria-label={`Số lượng ${name}`} className="min-w-8 text-center">
                {quantity}
              </output>
              <Button
                variant="secondary"
                size="sm"
                aria-label={`Thêm một ${name}`}
                disabled={quantity >= MAX_QUANTITY}
                onClick={() => onQuantity(quantity + 1)}
              >
                +
              </Button>
            </>
          )}
          <Button
            variant="remove"
            size="sm"
            aria-label={`Bỏ ${name}`}
            onClick={() => onQuantity(0)}
          >
            Bỏ
          </Button>
        </div>
      </div>
    </div>
  );
}
