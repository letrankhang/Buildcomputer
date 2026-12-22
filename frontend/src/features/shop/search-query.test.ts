import * as fc from "fast-check";
import { expect, it } from "vitest";
import { apiQuery, isFiltered, pageLink, readQuery } from "./search-query";

const empty = readQuery({});

it("a link keeps every filter and reads back as the same query", () => {
  const query = readQuery({
    brand: ["asus", "msi"],
    spec: "socket:AM4, AM5",
    minPrice: "1.500.000",
    sort: "CHEAPEST",
  });
  const link = pageLink("/cpu", query, 3);
  const params = new URL(link, "http://shop").searchParams;
  const read = Object.fromEntries(
    [...new Set(params.keys())].map((key) => [key, params.getAll(key)]),
  );
  expect(readQuery(read)).toEqual({ ...query, minPrice: "1500000", page: 3 });
});

it("the first page without filters is the plain address", () => {
  expect(pageLink("/cpu", empty, 1)).toBe("/cpu");
  expect(isFiltered(empty)).toBe(false);
  expect(apiQuery(empty, "cpu")).toBe("category=cpu&page=0");
});

it("whatever a link holds, the API gets a query it accepts", () => {
  const value = fc.oneof(fc.string(), fc.array(fc.string()), fc.constant(undefined));
  const params = fc.record({
    q: value,
    brand: value,
    spec: value,
    minPrice: value,
    sort: fc.oneof(value, fc.constantFrom("toString", "DEAREST")),
    page: fc.oneof(value, fc.integer().map(String)),
  });
  fc.assert(
    fc.property(params, (input) => {
      const { q, brand, minPrice, sort, page } = readQuery(input);
      expect(q).toMatch(/^\P{Cc}{0,200}$/u);
      expect(brand.length).toBeLessThanOrEqual(50);
      expect(minPrice).toMatch(/^\d{0,12}$/);
      expect(["NEWEST", "CHEAPEST", "DEAREST"]).toContain(sort);
      expect(page).toBeGreaterThanOrEqual(1);
      expect(page).toBeLessThanOrEqual(1000);
    }),
  );
});
