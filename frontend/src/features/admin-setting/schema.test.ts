import { expect, it } from "vitest";
import { settingsSchema } from "./schema";

const form = {
  name: "Máy tính An",
  hotline: "",
  email: "",
  address: "",
  bankName: "",
  bankAccount: "",
  bankOwner: "",
  transferHours: "24",
};

it("accepts a shop without contact details and bank account", () => {
  expect(settingsSchema.parse(form).transferHours).toBe(24);
});

it("names the missing parts of a bank account", () => {
  const result = settingsSchema.safeParse({ ...form, bankAccount: "0011" });
  expect(result.error?.issues.map(({ path }) => path[0])).toEqual(["bankName", "bankOwner"]);
});

it.each([
  ["hotline", "abc"],
  ["email", "x"],
  ["bankAccount", "12 34"],
  ["transferHours", "0"],
])("refuses %s %s", (field, value) => {
  const result = settingsSchema.safeParse({ ...form, [field]: value });
  expect(result.error?.issues.map(({ path }) => path[0])).toContain(field);
});
