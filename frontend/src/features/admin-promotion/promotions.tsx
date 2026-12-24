"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { type ReactNode, useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { LoadError } from "@/components/ui/load-error";
import { toast } from "@/components/ui/toaster";
import { formatDateTime, formatMoney } from "@/lib/format";
import {
  type Combo,
  type Coupon,
  type FlashSale,
  getPromotions,
  type Promotion,
  promotionsKey,
} from "./api";
import { PromotionForm } from "./promotion-form";
import type { Kind } from "./schema";

export function Promotions() {
  return (
    <>
      <h1 className="text-2xl font-semibold">Khuyến mãi</h1>
      <p className="mt-2 max-w-2xl text-ink-muted">
        Giá được tính theo thứ tự: giá bán, Flash Sale, combo, mã giảm giá, rồi mới cộng phí giao
        hàng. Muốn dừng một chương trình thì sửa và bỏ chọn Đang bật.
      </p>
      <Section<Coupon> kind="coupons" title="Mã giảm giá" add="Thêm mã giảm giá">
        {(coupon) => (
          <>
            <p className="font-medium">{coupon.code}</p>
            <p>{describe(coupon)}</p>
            <p>
              Đã dùng {coupon.used}
              {coupon.totalUses !== undefined && `/${coupon.totalUses}`} lượt
            </p>
          </>
        )}
      </Section>
      <Section<FlashSale> kind="flash-sales" title="Flash Sale" add="Thêm Flash Sale">
        {({ items }) => (
          <ul>
            {items.map(({ sku, name, price, quantity, sold }) => (
              <li key={sku} className="wrap-anywhere">
                {sku}, {name}: {formatMoney(price)}, đã bán {sold}/{quantity}
              </li>
            ))}
          </ul>
        )}
      </Section>
      <Section<Combo> kind="combos" title="Combo" add="Thêm combo">
        {({ items, discount }) => (
          <p className="wrap-anywhere">
            {items.map(({ name, quantity }) => `${name} x ${quantity}`).join(", ")}: giảm{" "}
            {formatMoney(discount)}
          </p>
        )}
      </Section>
    </>
  );
}

function describe({ percent, amount, maxDiscount, minOrder, scope, targets }: Coupon) {
  return [
    percent === undefined ? `Giảm ${formatMoney(amount ?? 0)}` : `Giảm ${percent}%`,
    maxDiscount !== undefined && `tối đa ${formatMoney(maxDiscount)}`,
    minOrder > 0 && `đơn từ ${formatMoney(minOrder)}`,
    scope !== "ORDER" && `chỉ cho ${targets.join(", ")}`,
  ]
    .filter(Boolean)
    .join(", ");
}

type SectionProps<T> = {
  kind: Kind;
  title: string;
  add: string;
  children: (promotion: T) => ReactNode;
};

function Section<T extends Promotion>({ kind, title, add, children }: SectionProps<T>) {
  const promotions = useQuery({
    queryKey: promotionsKey(kind),
    queryFn: () => getPromotions<T>(kind),
  });
  return (
    <section aria-label={title} className="mt-10 max-w-3xl">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-xl font-semibold">{title}</h2>
        <PromotionDialog kind={kind} title={add} />
      </div>
      {promotions.error && (
        <LoadError error={promotions.error} retry={() => void promotions.refetch()} />
      )}
      {promotions.data?.length === 0 && <p className="mt-4">Chưa có chương trình nào.</p>}
      <ul className="mt-4 flex flex-col gap-4">
        {promotions.data?.map((promotion) => (
          <li key={promotion.id} className="rounded-panel bg-surface-muted p-5 sm:p-7">
            <h3 className="font-semibold wrap-anywhere">{promotion.schedule.name}</h3>
            <p className="text-sm text-ink-muted">
              {promotion.schedule.active ? "Đang bật" : "Đang tắt"}, từ{" "}
              {formatDateTime(promotion.schedule.startsAt)} đến{" "}
              {formatDateTime(promotion.schedule.endsAt)}
            </p>
            <div className="mt-2">{children(promotion)}</div>
            <div className="mt-3">
              <PromotionDialog
                kind={kind}
                title={`Sửa ${promotion.schedule.name}`}
                promotion={promotion}
              />
            </div>
          </li>
        ))}
      </ul>
    </section>
  );
}

type PromotionDialogProps = { kind: Kind; title: string; promotion?: Promotion };

function PromotionDialog({ kind, title, promotion }: PromotionDialogProps) {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant={promotion ? "secondary" : "primary"} size="sm">
          {title}
        </Button>
      </DialogTrigger>
      <DialogContent title={title} description="Thời gian tính theo giờ Việt Nam.">
        <PromotionForm
          kind={kind}
          promotion={promotion}
          onSaved={async () => {
            await queryClient.invalidateQueries({ queryKey: promotionsKey(kind) });
            setOpen(false);
            toast.success("Đã lưu khuyến mãi");
          }}
        />
      </DialogContent>
    </Dialog>
  );
}
