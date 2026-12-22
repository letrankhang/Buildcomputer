import { expect, it } from "vitest";
import { checkoutSchema } from "./checkout-schema";

const form = (taxCode: string) => ({
  paymentMethod: "COD",
  note: "",
  invoice: { name: "Công ty A", taxCode, address: "Hà Nội", email: "a@example.com" },
});

it.each(["0123456789", "0123456789-001", "001234567890"])("%s is a tax code", (code) => {
  expect(checkoutSchema(true).safeParse(form(code)).success).toBe(true);
});

it.each(["", "123", "0123456789-1", "01234567891"])("%s is no tax code", (code) => {
  const result = checkoutSchema(true).safeParse(form(code));
  expect(result.error?.issues[0]?.path).toEqual(["invoice", "taxCode"]);
});

it("invoice fields do not matter when no invoice is wanted", () => {
  expect(checkoutSchema(false).parse(form("")).invoice).toBeUndefined();
});
