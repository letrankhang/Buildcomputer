import * as fc from "fast-check";
import { expect, it } from "vitest";
import { loginPath, nextPath } from "./next-path";

const origin = "https://shop.example";
const hostile = fc
  .array(fc.constantFrom("/", "\\", ".", "@", ":", "\t", "\n", " ", "%2f", "evil.example", "https"))
  .map((parts) => parts.join(""));

it("no value in the address ever leads to another website", () => {
  fc.assert(
    fc.property(fc.oneof(fc.string(), fc.webUrl(), hostile), (wanted) => {
      const next = nextPath(`?${new URLSearchParams({ tiep: wanted })}`, origin);
      expect(new URL(next, origin).origin).toBe(origin);
    }),
    { numRuns: 2000 },
  );
});

it("a page of the shop survives the way through the login page", () => {
  const segment = fc.stringMatching(/^[a-z0-9-]{1,12}$/);
  const query = fc.dictionary(segment, fc.string({ unit: "grapheme" }), { maxKeys: 3 });
  fc.assert(
    fc.property(fc.array(segment, { minLength: 1 }), query, (path, values) => {
      const search = new URLSearchParams(values).toString();
      const page = `/${path.join("/")}${search && `?${search}`}`;
      expect(nextPath(new URL(loginPath(page), origin).search, origin)).toBe(page);
    }),
  );
});
