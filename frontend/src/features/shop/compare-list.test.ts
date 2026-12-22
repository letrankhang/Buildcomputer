import { beforeEach, expect, it } from "vitest";
import { clearCompareList, comparePath, toggleCompared, useCompareList } from "./compare-list";

const laptop = (id: number) => ({ id, group: 1, name: `Laptop ${id}` });
const ids = () => useCompareList.getState().products.map(({ id }) => id);

beforeEach(clearCompareList);

it("adds and removes a product", () => {
  expect(toggleCompared(laptop(1))).toBeUndefined();
  expect(toggleCompared(laptop(2))).toBeUndefined();
  expect(ids()).toEqual([1, 2]);
  expect(toggleCompared(laptop(1))).toBeUndefined();
  expect(ids()).toEqual([2]);
});

it("refuses a fifth product and a product of another category", () => {
  [1, 2, 3].forEach((id) => toggleCompared(laptop(id)));
  expect(toggleCompared({ id: 9, group: 2, name: "CPU" })).toContain("cùng danh mục");
  toggleCompared(laptop(4));
  expect(toggleCompared(laptop(5))).toContain("tối đa 4");
  expect(ids()).toEqual([1, 2, 3, 4]);
});

it("repeats the parameter for each product", () => {
  expect(comparePath([3, 7])).toBe("/so-sanh?ids=3&ids=7");
});
