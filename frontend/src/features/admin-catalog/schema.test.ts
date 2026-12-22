import { expect, it } from "vitest";
import { categorySchema, specSchema } from "./schema";

const spec = {
  label: "Màu",
  code: "color",
  type: "CHOICE",
  unit: "",
  options: " Đen \n\nTrắng",
  required: false,
  filterable: true,
  position: "5",
};

it("reads one option per line", () => {
  expect(specSchema.parse(spec)).toMatchObject({ options: ["Đen", "Trắng"], position: 5 });
});

it.each([
  [{ options: " \n " }, "options"],
  [{ type: "TEXT" }, "type"],
  [{ code: "Màu" }, "code"],
  [{ position: "-1" }, "position"],
])("refuses %j", (change, field) => {
  const result = specSchema.safeParse({ ...spec, ...change });
  expect(result.error?.issues.map(({ path }) => path[0])).toEqual([field]);
});

it("a category without a parent is a top level one", () => {
  const form = { name: "A", slug: "", parentId: "", position: "1", active: true };
  expect(categorySchema.parse(form).parentId).toBeUndefined();
  expect(categorySchema.parse({ ...form, parentId: "3" }).parentId).toBe(3);
});
