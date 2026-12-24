"use client";

import { EmptyState } from "@/components/empty-state";
import Image from "next/image";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { LoadError } from "@/components/ui/load-error";
import { formatMoney } from "@/lib/format";
import { type Cart, type CartLine, removeAssembly, removeFromCart, setQuantity } from "./api";
import { ShippingEstimate } from "./shipping-estimate";
import { useCart, useCartChange } from "./use-cart";

const MAX_QUANTITY = 99;

export function CartView() {
  const cart = useCart();
  if (cart.error) {
    return <LoadError error={cart.error} retry={() => void cart.refetch()} />;
  }
  if (!cart.data) {
    return <p className="mt-6 text-ink-muted">Đang tải…</p>;
  }
  const { lines, subtotal, discounts, ready, assemblies, assemblyFee = 0 } = cart.data;
  if (lines.length === 0) {
    return (
      <EmptyState text="Giỏ hàng đang trống.">
        <Button asChild>
          <Link href="/">Xem sản phẩm</Link>
        </Button>
        <Button asChild variant="secondary">
          <Link href="/build-pc">Tự chọn linh kiện</Link>
        </Button>
      </EmptyState>
    );
  }
  return (
    <div className="mt-6 grid gap-8 lg:grid-cols-[1fr_20rem]">
      <div className="min-w-0">
        <ul aria-label="Sản phẩm trong giỏ" className="flex flex-col">
          {lines.map((line) => (
            <Line key={line.variantId} line={line} />
          ))}
        </ul>
        {assemblies.map((assembly, index) => (
          <Assembly key={assembly.id} name={`Bộ ${index + 1}`} assembly={assembly} />
        ))}
      </div>
      <section aria-label="Tạm tính" className="h-fit rounded-panel bg-surface-muted p-5 sm:p-7">
        <p className="flex justify-between gap-4 text-lg font-semibold">
          <span>Tiền hàng</span>
          <span>{formatMoney(subtotal)}</span>
        </p>
        {discounts.map(({ name, amount }) => (
          <p key={name} className="mt-2 flex justify-between gap-4">
            <span className="wrap-anywhere">{name}</span>
            <span>{formatMoney(-amount)}</span>
          </p>
        ))}
        {assemblies.length > 0 && (
          <p className="mt-2 flex justify-between gap-4">
            <span>Phí lắp ráp {assemblies.length} bộ</span>
            <span>{formatMoney(assemblyFee * assemblies.length)}</span>
          </p>
        )}
        {ready && (
          <Button asChild className="mt-4 w-full">
            <Link href="/dat-hang">Đặt hàng</Link>
          </Button>
        )}
        {!ready && (
          <p role="alert" className="mt-3 text-sm text-danger">
            Hãy sửa hoặc xóa sản phẩm được đánh dấu trước khi đặt hàng.
          </p>
        )}
        <ShippingEstimate
          subtotal={discounts.reduce((left, { amount }) => left - amount, subtotal)}
        />
      </section>
    </div>
  );
}

function Assembly({ name, assembly }: { name: string; assembly: Cart["assemblies"][number] }) {
  const remove = useCartChange(() => removeAssembly(assembly.id), "Đã bỏ dịch vụ lắp ráp");
  return (
    <section className="mt-4 rounded-panel bg-surface-muted p-5 sm:p-7">
      <h2 className="font-semibold">Lắp ráp và kiểm tra: {name}</h2>
      <p className="mt-1 text-sm wrap-anywhere text-ink-muted">
        {assembly.parts.map((part) => `${part.name} x ${part.quantity}`).join(", ")}
      </p>
      <Button
        variant="ghost"
        size="sm"
        className="mt-2"
        aria-label={`Chỉ mua linh kiện cho ${name}`}
        loading={remove.isPending}
        onClick={() => remove.mutate(undefined)}
      >
        Chỉ mua linh kiện
      </Button>
    </section>
  );
}

function problemOf({ problem, available }: CartLine): string | undefined {
  switch (problem) {
    case "NOT_SOLD":
      return "Sản phẩm này không còn bán nữa";
    case "OUT_OF_STOCK":
      return "Đã hết hàng";
    case "NOT_ENOUGH":
      return `Chỉ còn ${available} sản phẩm`;
    default:
      return undefined;
  }
}

function Line({ line }: { line: CartLine }) {
  const { variantId, name, slug, sku, imageUrl, price, listPrice, quantity } = line;
  const change = useCartChange((next: number) => setQuantity(variantId, next));
  const remove = useCartChange(() => removeFromCart(variantId));
  const busy = change.isPending || remove.isPending;
  const problem = problemOf(line);
  return (
    <li className="grid grid-cols-[5rem_1fr] gap-4 border-b border-line py-4">
      <div className="relative aspect-square overflow-hidden rounded-control border border-line">
        {imageUrl && <Image src={imageUrl} alt="" fill sizes="5rem" className="object-contain" />}
      </div>
      <div className="min-w-0">
        <div className="flex flex-wrap justify-between gap-x-4">
          <Link href={`/san-pham/${slug}`} className="font-medium wrap-anywhere hover:underline">
            {name}
          </Link>
          <span className="font-semibold">{formatMoney(price * quantity)}</span>
        </div>
        <p className="text-sm wrap-anywhere text-ink-muted">
          {sku}, {formatMoney(price)}
          {price < listPrice && (
            <>
              {" "}
              <del>{formatMoney(listPrice)}</del>
            </>
          )}
        </p>
        {problem && <p className="mt-1 text-sm text-danger">{problem}</p>}
        <div className="mt-2 flex flex-wrap items-center gap-2">
          <Button
            variant="secondary"
            size="sm"
            aria-label={`Bớt một ${name}`}
            disabled={busy || quantity <= 1}
            onClick={() => change.mutate(quantity - 1)}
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
            disabled={busy || quantity >= MAX_QUANTITY}
            onClick={() => change.mutate(quantity + 1)}
          >
            +
          </Button>
          {line.problem === "NOT_ENOUGH" && line.available !== undefined && (
            <Button
              variant="secondary"
              size="sm"
              disabled={busy}
              onClick={() => change.mutate(line.available ?? 1)}
            >
              Lấy {line.available} cái còn lại
            </Button>
          )}
          <Button
            variant="remove"
            size="sm"
            aria-label={`Xóa ${name}`}
            disabled={busy}
            onClick={() => remove.mutate(undefined)}
          >
            Xóa
          </Button>
        </div>
      </div>
    </li>
  );
}
