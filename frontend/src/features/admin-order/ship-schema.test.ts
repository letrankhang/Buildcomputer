import { expect, it } from "vitest";
import { BY_HAND, shipSchema } from "./ship-schema";

const check = (serials: string, required: boolean) =>
  shipSchema.safeParse({
    provider: BY_HAND,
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

it("asks for a tracking code only when no connected carrier is chosen", () => {
  const empty = { carrier: "", trackingCode: "", lines: [] };
  expect(shipSchema.safeParse({ ...empty, provider: "ghn" }).data).toEqual({
    provider: "ghn",
    serials: {},
  });
  expect(
    shipSchema.safeParse({ ...empty, provider: BY_HAND }).error?.issues.map(({ path }) => path[0]),
  ).toEqual(["carrier", "trackingCode"]);
});
