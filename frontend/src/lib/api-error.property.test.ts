import * as fc from "fast-check";
import { expect, it } from "vitest";
import { ApiError } from "./api-error";

it("every failed response becomes an error that a customer can read", () => {
  const status = fc.integer({ min: 400, max: 599 });
  const problem = fc.record(
    {
      code: fc.oneof(fc.string(), fc.anything()),
      detail: fc.oneof(fc.string({ maxLength: 3 }), fc.anything()),
      errors: fc.oneof(fc.constant([]), fc.anything()),
    },
    { requiredKeys: [] },
  );
  fc.assert(
    fc.property(status, fc.oneof(fc.anything(), problem), (code, body) => {
      const error = ApiError.fromResponse(code, body);
      expect(error.status).toBe(code);
      expect(typeof error.message).toBe("string");
      expect(error.message.trim()).not.toBe("");
      expect(Array.isArray(error.errors)).toBe(true);
    }),
    {
      examples: [
        [400, { code: "X", detail: " " }],
        [400, { code: "X", detail: "Sai", errors: "no list" }],
      ],
    },
  );
});
