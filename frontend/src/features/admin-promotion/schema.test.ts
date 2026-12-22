import { describe, expect, it } from "vitest";
import { type Kind, promotionSchema, type PromotionValues } from "./schema";

const EMPTY: PromotionValues = {
  name: "Tháng 12",
  startsAt: "2030-01-01T07:00",
  endsAt: "2030-01-02T07:00",
  active: true,
  code: "GIAM5",
  percent: "",
  amount: "",
  maxDiscount: "",
  minOrder: "",
  scope: "ORDER",
  targets: "",
  totalUses: "",
  usesPerCustomer: "",
  discount: "",
  items: [],
};

const parse = (kind: Kind, values: Partial<PromotionValues>) =>
  promotionSchema(kind).safeParse({ ...EMPTY, ...values });
const problems = (kind: Kind, values: Partial<PromotionValues>) =>
  parse(kind, values).error?.issues.map(({ path }) => path.join("."));

describe("promotionSchema", () => {
  it("reads a coupon and leaves out what is empty", () => {
    const { data } = parse("coupons", { percent: "5", maxDiscount: "300.000" });
    expect(data).toMatchObject({
      schedule: { startsAt: "2030-01-01T00:00:00.000Z" },
      percent: 5,
      maxDiscount: 300_000,
      minOrder: 0,
      targets: [],
    });
    expect(data).toHaveProperty("amount", undefined);
  });

  it("wants either a percentage or an amount", () => {
    expect(problems("coupons", {})).toEqual(["percent"]);
    expect(problems("coupons", { percent: "5", amount: "1000" })).toEqual(["percent"]);
    expect(problems("coupons", { percent: "500" })).toEqual(["percent"]);
  });

  it("names the wrong field of a product", () => {
    expect(problems("flash-sales", { items: [{ sku: "A", price: "x", quantity: "1" }] })).toEqual([
      "items.0.price",
    ]);
    expect(problems("combos", { discount: "1000" })).toEqual(["items"]);
  });

  it("does not end before it starts", () => {
    expect(problems("coupons", { percent: "5", endsAt: "2029-01-01T00:00" })).toEqual(["endsAt"]);
  });
});
