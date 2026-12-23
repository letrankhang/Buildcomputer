import { expect, it } from "vitest";
import { documentSchema, transferSchema } from "./schema";

const line = { variantId: 1, sku: "A", name: "A", warrantyMonths: 12, quantity: "2" };
const form = (change: object) => ({
  supplierId: "3",
  warehouseId: "1",
  reason: "Hỏng",
  lines: [{ ...line, unitCost: "1.000", serials: "", ...change }],
});

it("reads serials from a scanner, one per line or separated by commas", () => {
  const read = documentSchema("ISSUE").parse(form({ serials: "sn-1\nsn-2, " }));
  expect(read.lines[0]?.serials).toEqual(["sn-1", "sn-2"]);
  expect(read.lines[0]?.unitCost).toBeUndefined();
  expect(read.supplierId).toBeUndefined();
});

it.each([
  ["ISSUE", { serials: "a A" }, "serials"],
  ["ISSUE", { serials: "a b c" }, "serials"],
  ["ISSUE", { serials: "số1" }, "serials"],
  ["ISSUE", { quantity: "0" }, "quantity"],
  ["RECEIPT", { unitCost: "" }, "unitCost"],
] as const)("a wrong line of %s with %j is refused", (type, change, field) => {
  const result = documentSchema(type).safeParse(form(change));
  expect(result.error?.issues[0]?.path).toEqual(["lines", 0, field]);
});

it("a transfer needs two different warehouses", () => {
  const transfer = (toWarehouseId: string) => ({
    fromWarehouseId: "1",
    toWarehouseId,
    reason: "",
    lines: [line],
  });
  expect(transferSchema.parse(transfer("2")).toWarehouseId).toBe(2);
  expect(transferSchema.safeParse(transfer("1")).error?.issues[0]?.path).toEqual(["toWarehouseId"]);
});

it("only a count may find nothing", () => {
  expect(documentSchema("STOCKTAKE").safeParse(form({ quantity: "0" })).success).toBe(true);
});
