import type { components } from "@/lib/api-types";
import { formatNumber, toLocalInput } from "@/lib/format";
import { http } from "@/lib/http";
import type { Kind, PromotionBody, PromotionValues } from "./schema";

type Schemas = components["schemas"];
export type Coupon = Schemas["CouponResponse"];
export type FlashSale = Schemas["FlashSaleResponse"];
export type Combo = Schemas["ComboResponse"];
export type Promotion = Coupon | FlashSale | Combo;

export const promotionsKey = (kind: Kind) => ["admin", "promotions", kind];

export async function getPromotions<T extends Promotion>(kind: Kind): Promise<T[]> {
  return (await http.get<T[]>(`/admin/${kind}`)).data;
}

export async function savePromotion(kind: Kind, id: number | undefined, body: PromotionBody) {
  await (id === undefined
    ? http.post(`/admin/${kind}`, body)
    : http.put(`/admin/${kind}/${id}`, body));
}

const money = (value?: number) => (value === undefined ? "" : formatNumber(value));
const count = (value?: number) => (value === undefined ? "" : String(value));

export const NO_ITEM = { sku: "", price: "", quantity: "1" };

const toItem = (item: { sku: string; quantity: number; price?: number }) => ({
  sku: item.sku,
  price: money(item.price),
  quantity: String(item.quantity),
});

export function toValues(promotion?: Promotion): PromotionValues {
  const coupon = promotion && "code" in promotion ? promotion : undefined;
  const items = promotion && "items" in promotion ? promotion.items : undefined;
  return {
    name: promotion?.schedule.name ?? "",
    startsAt: promotion ? toLocalInput(promotion.schedule.startsAt) : "",
    endsAt: promotion ? toLocalInput(promotion.schedule.endsAt) : "",
    active: promotion?.schedule.active ?? true,
    code: coupon?.code ?? "",
    percent: count(coupon?.percent),
    amount: money(coupon?.amount),
    maxDiscount: money(coupon?.maxDiscount),
    minOrder: money(coupon?.minOrder),
    scope: coupon?.scope ?? "ORDER",
    targets: coupon?.targets.join(", ") ?? "",
    totalUses: count(coupon?.totalUses),
    usesPerCustomer: count(coupon?.usesPerCustomer),
    discount: promotion && "discount" in promotion ? money(promotion.discount) : "",
    items: items?.map(toItem) ?? [NO_ITEM],
  };
}
