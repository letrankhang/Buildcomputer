import { expect, it } from "vitest";
import { fromLocalInput, toLocalInput } from "@/lib/format";
import type { Spec } from "./api";
import { specInputs, variantSchema } from "./schema";

const spec = (code: string, type: Spec["type"], options: string[] = []) =>
  ({ code, type, options, required: true }) as Spec;

const specs = [
  spec("tdp_w", "NUMBER"),
  spec("has_igpu", "BOOLEAN"),
  spec("socket", "CHOICE", ["AM5"]),
  spec("sockets", "MULTI_CHOICE", ["AM4", "AM5"]),
  spec("note", "TEXT"),
];
const values = { tdp_w: 65.5, has_igpu: false, socket: "AM5", sockets: ["AM5"], note: "a" };
const form = {
  sku: "CPU-1",
  name: "",
  listPrice: "1.500.000",
  salePrice: "",
  saleFrom: "",
  saleUntil: "",
  position: "1",
  active: true,
  comingSoon: false,
  specs: specInputs(specs, values),
};

it("gives back the specifications it was filled with", () => {
  expect(variantSchema(specs).parse(form)).toMatchObject({ listPrice: 1_500_000, specs: values });
});

it("leaves out empty specifications and the empty sale", () => {
  const read = variantSchema(specs).parse({ ...form, specs: specInputs(specs) });
  expect(read.specs).toEqual({});
  expect(read.salePrice).toBeUndefined();
});

it.each(["1.000", "12a", "-5"])("does not guess the number in %s", (text) => {
  const result = variantSchema(specs).safeParse({ ...form, specs: { tdp_w: text } });
  expect(result.error?.issues[0]?.path).toEqual(["specs", "tdp_w"]);
});

it.each(["1,5", "1.50", "0", "abc", "200000000000"])("refuses the price %s", (listPrice) => {
  expect(variantSchema(specs).safeParse({ ...form, listPrice }).success).toBe(false);
});

it("reads and shows times of Vietnam whatever the computer is set to", () => {
  expect(fromLocalInput("2030-01-01T00:30")).toBe("2029-12-31T17:30:00.000Z");
  expect(toLocalInput("2029-12-31T17:30:00Z")).toBe("2030-01-01T00:30");
});
