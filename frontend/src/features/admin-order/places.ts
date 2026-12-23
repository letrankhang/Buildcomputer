import type { AdminOrder } from "./api";

type Place = {
  warehouseId: number;
  warehouse: string;
  goods: { name: string; quantity: number }[];
};

export function placesOf(goods: AdminOrder["goods"]): Place[] {
  const places = new Map<number, Place>();
  for (const { name, warehouses } of goods) {
    for (const { warehouseId, warehouse, quantity } of warehouses) {
      const place = places.get(warehouseId) ?? { warehouseId, warehouse, goods: [] };
      place.goods.push({ name, quantity });
      places.set(warehouseId, place);
    }
  }
  return [...places.values()].sort((a, b) => a.warehouseId - b.warehouseId);
}
