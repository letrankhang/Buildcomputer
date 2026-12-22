"use client";

import Image from "next/image";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { formatMoney } from "@/lib/format";
import { useSettled } from "@/lib/use-settled";
import type { BuildItem, Slot } from "./build-url";
import { useParts } from "./use-build";

type PartPickerProps = { slot: Slot; items: BuildItem[]; onPick: (variantId: number) => void };

export function PartPicker({ slot, items, onPick }: PartPickerProps) {
  const [text, setText] = useState("");
  const [all, setAll] = useState(false);
  const [page, setPage] = useState(0);
  const q = useSettled(text.trim(), 300);
  const parts = useParts({ slot, items, q, all, page });

  return (
    <>
      <Input
        label="Tìm theo tên"
        value={text}
        maxLength={100}
        onChange={(event) => {
          setText(event.target.value);
          setPage(0);
        }}
      />
      <div className="mt-3">
        <Checkbox
          label="Hiện cả linh kiện không tương thích"
          checked={all}
          onChange={(event) => {
            setAll(event.target.checked);
            setPage(0);
          }}
        />
      </div>
      {parts.error ? (
        <LoadError error={parts.error} retry={() => void parts.refetch()} />
      ) : !parts.data ? (
        <p className="mt-4 text-ink-muted">Đang tải…</p>
      ) : (
        <>
          <p role="status" className="mt-4 text-sm text-ink-muted">
            {parts.data.total === 0
              ? "Không có linh kiện nào phù hợp."
              : `${parts.data.total} linh kiện`}
          </p>
          <ul className="mt-1">
            {parts.data.items.map((part) => (
              <li
                key={part.variantId}
                className="grid grid-cols-[3.5rem_1fr] gap-3 border-b border-line py-3"
              >
                <div className="relative aspect-square overflow-hidden rounded-control border border-line">
                  {part.imageUrl && (
                    <Image
                      src={part.imageUrl}
                      alt=""
                      fill
                      sizes="4rem"
                      className="object-contain"
                    />
                  )}
                </div>
                <div className="min-w-0">
                  <p className="font-medium wrap-anywhere">{part.name}</p>
                  <p>{formatMoney(part.price)}</p>
                  {part.results.map((finding) => (
                    <p key={finding.rule} className="text-sm text-danger">
                      {finding.message}
                    </p>
                  ))}
                  <Button
                    size="sm"
                    variant="secondary"
                    className="mt-2"
                    disabled={!part.inStock}
                    aria-label={part.inStock ? `Chọn ${part.name}` : undefined}
                    onClick={() => onPick(part.variantId)}
                  >
                    {part.inStock ? "Chọn" : "Hết hàng"}
                  </Button>
                </div>
              </li>
            ))}
          </ul>
          {parts.data.total > parts.data.size && <Pagination {...parts.data} onChange={setPage} />}
        </>
      )}
    </>
  );
}
