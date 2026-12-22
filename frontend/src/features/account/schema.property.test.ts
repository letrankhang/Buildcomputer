import * as fc from "fast-check";
import { expect, it } from "vitest";
import { type Province, PROVINCES } from "@/lib/provinces";
import { addressSchema } from "./schema";

const text = (max: number) =>
  fc.string({ unit: "grapheme", minLength: 1, maxLength: 40 }).filter((value) => {
    const { length } = value.trim();
    return length > 0 && length <= max;
  });
const phone = fc
  .tuple(
    fc.constantFrom("0", "+84"),
    fc.array(fc.tuple(fc.constantFrom("", " ", ".", "-"), fc.nat(9)), {
      minLength: 9,
      maxLength: 10,
    }),
  )
  .map(([prefix, digits]) => prefix + digits.flat().join(""));

it("a correct address is accepted and nothing the customer typed gets lost", () => {
  const address = fc.record({
    recipient: text(100),
    phone,
    province: fc.constantFrom(...(Object.keys(PROVINCES) as Province[])),
    ward: text(100),
    street: text(200),
    makeDefault: fc.boolean(),
  });
  fc.assert(
    fc.property(address, (typed) => {
      expect(addressSchema.parse(typed)).toEqual({
        ...typed,
        recipient: typed.recipient.trim(),
        ward: typed.ward.trim(),
        street: typed.street.trim(),
      });
    }),
  );
});
