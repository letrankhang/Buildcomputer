import type { components } from "@/lib/api-types";

export type BuildItem = components["schemas"]["BuildItem"];
export type Slot = BuildItem["slot"];

type SlotInfo = { label: string; repeatable?: boolean; optional?: string };

export const SLOTS: Record<Slot, SlotInfo> = {
  CPU: { label: "CPU" },
  MAINBOARD: { label: "Mainboard" },
  RAM: { label: "RAM", repeatable: true },
  GPU: { label: "Card đồ họa", optional: "Cần khi CPU không có đồ họa tích hợp" },
  STORAGE: { label: "Ổ cứng", repeatable: true },
  PSU: { label: "Nguồn" },
  CASE: { label: "Vỏ máy" },
  COOLER: { label: "Tản nhiệt", optional: "Cần khi CPU không kèm tản nhiệt" },
};
export const SLOT_NAMES = Object.keys(SLOTS) as Slot[];
export const MAX_QUANTITY = 8;

const MAX_ITEMS = 20;
const ITEM = /^([A-Z]+):(\d{1,15}):([1-8])$/;
const isSlot = (name: string): name is Slot => Object.hasOwn(SLOTS, name);

export const itemText = ({ slot, variantId, quantity }: BuildItem) =>
  `${slot}:${variantId}:${quantity}`;

export function readBuild(params: URLSearchParams): BuildItem[] {
  let items: BuildItem[] = [];
  for (const text of params.getAll("pc").slice(0, MAX_ITEMS)) {
    const [, slot = "", id, quantity] = ITEM.exec(text) ?? [];
    if (isSlot(slot) && !items.some((item) => item.variantId === Number(id))) {
      items = addPart(items, slot, Number(id), SLOTS[slot].repeatable ? Number(quantity) : 1);
    }
  }
  return items;
}

export function buildQuery(items: BuildItem[]): string {
  return items.map((item) => `pc=${itemText(item)}`).join("&");
}

export function readSavedId(params: URLSearchParams): number | undefined {
  const id = params.get("luu") ?? "";
  return /^[1-9]\d{0,14}$/.test(id) ? Number(id) : undefined;
}

export function buildPath(items: BuildItem[], savedId?: number): string {
  const search = [savedId ? `luu=${savedId}` : "", buildQuery(items)].filter(Boolean).join("&");
  return search ? `/build-pc?${search}` : "/build-pc";
}

export function addPart(items: BuildItem[], slot: Slot, variantId: number, quantity = 1) {
  const same = items.find((item) => item.variantId === variantId);
  if (same) {
    return SLOTS[slot].repeatable ? setQuantity(items, variantId, same.quantity + quantity) : items;
  }
  const kept = SLOTS[slot].repeatable ? items : items.filter((item) => item.slot !== slot);
  return [...kept, { slot, variantId, quantity }].slice(0, MAX_ITEMS);
}

export function setQuantity(items: BuildItem[], variantId: number, quantity: number) {
  const allowed = Math.min(MAX_QUANTITY, quantity);
  return items
    .map((item) => (item.variantId === variantId ? { ...item, quantity: allowed } : item))
    .filter((item) => item.quantity > 0);
}
