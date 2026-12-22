import * as fc from "fast-check";
import { expect, it } from "vitest";
import { ApiError } from "./api-error";

it("every failed response becomes an error that a customer can read", () => {
  const status = fc.integer({ min: 400, max: 599 });
  const problem = fc.record(
    { code: fc.anything(), detail: fc.anything(), errors: fc.anything() },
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
  );
});
