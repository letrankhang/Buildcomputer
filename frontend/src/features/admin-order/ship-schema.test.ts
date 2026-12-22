import { expect, it } from "vitest";
import { shipSchema } from "./ship-schema";

const check = (serials: string, required: boolean) =>
  shipSchema.safeParse({
    carrier: "GHN",
    trackingCode: "VD1",
    lines: [{ variantId: 1, needed: 2, required, serials }],
  });

it.each([
  ["A1\nA2", true],
  ["a1, a2", true],
  ["", false],
  ["A1", false],
])("%j is enough when required is %s", (serials, required) => {
  expect(check(serials, required).success).toBe(true);
});

it.each([
  ["", true, "Cần 2 serial, đang có 0"],
  ["A1 A2 A3", false, "Cần 2 serial, đang có 3"],
  ["A1 a1", true, "Có serial bị nhập hai lần"],
])("%j is refused", (serials, required, message) => {
  expect(check(serials, required).error?.issues[0]?.message).toBe(message);
});
