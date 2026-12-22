import * as fc from "fast-check";
import { expect, it } from "vitest";
import {
  addPart,
  type BuildItem,
  buildPath,
  buildQuery,
  readBuild,
  readSavedId,
  setQuantity,
  SLOT_NAMES,
  SLOTS,
} from "./build-url";

const read = (query: string) => readBuild(new URLSearchParams(query));

it("ignores what is not a part", () => {
  expect(read("pc=CPU:1:1&pc=FAN:2:1&pc=RAM:x:1&pc=RAM:3:9&pc=toString:4:1&q=1")).toEqual([
    { slot: "CPU", variantId: 1, quantity: 1 },
  ]);
});

it("replaces a CPU, but keeps the other memory kits", () => {
  const items = read("pc=CPU:1:1&pc=RAM:2:1");
  expect(buildQuery(addPart(items, "CPU", 5))).toBe("pc=RAM:2:1&pc=CPU:5:1");
  expect(buildQuery(addPart(items, "RAM", 6))).toBe("pc=CPU:1:1&pc=RAM:2:1&pc=RAM:6:1");
  expect(buildQuery(addPart(items, "RAM", 2))).toBe("pc=CPU:1:1&pc=RAM:2:2");
});

it("remembers which saved build is open", () => {
  const path = buildPath(read("pc=RAM:2:1"), 7);
  expect(path).toBe("/build-pc?luu=7&pc=RAM:2:1");
  expect(readSavedId(new URL(path, "http://x").searchParams)).toBe(7);
  expect(readSavedId(new URLSearchParams("luu=../1"))).toBeUndefined();
  expect(buildPath([])).toBe("/build-pc");
});

it("removes a part whose quantity becomes zero", () => {
  expect(setQuantity(read("pc=RAM:2:1"), 2, 0)).toEqual([]);
});

it("always gives a build the API accepts, and reads its own address back", () => {
  const change = fc.tuple(
    fc.constantFrom(...SLOT_NAMES),
    fc.integer({ min: 0, max: 7 }),
    fc.integer({ min: 0, max: 12 }),
  );
  fc.assert(
    fc.property(fc.array(change, { maxLength: 60 }), (changes) => {
      let items: BuildItem[] = [];
      for (const [slot, number, quantity] of changes) {
        const id = SLOT_NAMES.indexOf(slot) * 100 + number;
        items = setQuantity(addPart(items, slot, id), id, SLOTS[slot].repeatable ? quantity : 1);
      }
      expect(items.length).toBeLessThanOrEqual(20);
      expect(items.every(({ quantity }) => quantity >= 1 && quantity <= 8)).toBe(true);
      for (const slot of SLOT_NAMES.filter((name) => !SLOTS[name].repeatable)) {
        expect(items.filter((item) => item.slot === slot).length).toBeLessThanOrEqual(1);
      }
      expect(read(buildQuery(items))).toEqual(items);
    }),
  );
});
