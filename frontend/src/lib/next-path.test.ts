import { expect, it } from "vitest";
import { loginPath, nextPath } from "./next-path";

const origin = "https://shop.example";

it("returns to the page that asked for the login", () => {
  const search = new URL(loginPath("/tai-khoan?a=1"), origin).search;
  expect(nextPath(search, origin)).toBe("/tai-khoan?a=1");
  expect(nextPath("", origin)).toBe("/");
});

it.each([
  "https://evil.example",
  "//evil.example",
  "/\\evil.example",
  "/\t/evil.example",
  "/.//evil.example",
  "javascript:alert(1)",
  "http://[",
])("never leaves the website for %j", (wanted) => {
  expect(nextPath(`?${new URLSearchParams({ tiep: wanted })}`, origin)).toBe("/");
});
