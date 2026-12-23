"use client";

import { useMutation } from "@tanstack/react-query";
import { type KeyboardEvent, useState } from "react";
import { Button } from "@/components/ui/button";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { errorMessage } from "@/lib/form-error";
import { getStocks, onHandAt, type Stock } from "./api";

type VariantPickerProps = { warehouseId: number; onPick: (stock: Stock) => void };

export function VariantPicker({ warehouseId, onPick }: VariantPickerProps) {
  const [text, setText] = useState("");
  const search = useMutation({ mutationFn: (q: string) => getStocks({ q, size: 8 }) });

  function pick(stock: Stock) {
    onPick(stock);
    setText("");
    search.reset();
  }

  function searchOnEnter(event: KeyboardEvent) {
    if (event.key === "Enter") {
      event.preventDefault();
      search.mutate(text.trim());
    }
  }

  return (
    <div className="rounded-control border border-line p-3">
      <div className="flex flex-wrap items-end gap-2">
        <div className="min-w-0 flex-1 basis-52">
          <Input
            label="Thêm sản phẩm theo tên hoặc mã SKU"
            value={text}
            maxLength={100}
            onChange={(event) => setText(event.target.value)}
            onKeyDown={searchOnEnter}
          />
        </div>
        <Button
          type="button"
          variant="secondary"
          loading={search.isPending}
          onClick={() => search.mutate(text.trim())}
        >
          Tìm sản phẩm
        </Button>
      </div>
      <FormAlert message={search.error ? errorMessage(search.error) : undefined} />
      <div role="status">
        {search.data?.items.length === 0 && (
          <p className="mt-3 text-sm text-ink-muted">Không tìm thấy sản phẩm nào.</p>
        )}
      </div>
      {search.data && search.data.items.length > 0 && (
        <ul className="mt-3 flex flex-col gap-1">
          {search.data.items.map((stock) => (
            <li key={stock.variantId}>
              <button
                type="button"
                onClick={() => pick(stock)}
                className="w-full rounded-control px-2 py-2 text-left wrap-anywhere hover:bg-surface-muted"
              >
                <span className="font-medium">{stock.sku}</span> {stock.name}
                <span className="text-sm text-ink-muted">, tồn {onHandAt(stock, warehouseId)}</span>
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
