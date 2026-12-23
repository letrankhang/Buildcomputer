import { expect, it } from "vitest";
import { placesOf } from "./places";

const goods = (name: string, ...held: [number, number][]) => ({
  variantId: 1,
  sku: name,
  name,
  warrantyMonths: 0,
  quantity: 0,
  serials: [],
  warehouses: held.map(([warehouseId, quantity]) => ({
    warehouseId,
    warehouse: `Kho ${warehouseId}`,
    quantity,
  })),
});

it("lists what each warehouse holds of an order", () => {
  expect(placesOf([goods("RAM", [2, 1]), goods("SSD", [1, 1], [2, 3])])).toEqual([
    { warehouseId: 1, warehouse: "Kho 1", goods: [{ name: "SSD", quantity: 1 }] },
    {
      warehouseId: 2,
      warehouse: "Kho 2",
      goods: [
        { name: "RAM", quantity: 1 },
        { name: "SSD", quantity: 3 },
      ],
    },
  ]);
});
