import { expect, it } from "vitest";
import { periodRange, pointLabel } from "./period";

it("uses the day in Vietnam, also shortly after midnight there", () => {
  const now = new Date("2026-02-28T17:30:00Z");
  expect(periodRange("WEEK", now)).toEqual({ from: "2026-02-23", to: "2026-03-01", period: "DAY" });
  expect(periodRange("MONTH", now).from).toBe("2026-01-31");
});

it("covers twelve whole months, also from the 31st", () => {
  const range = periodRange("YEAR", new Date("2026-01-31T03:00:00Z"));
  expect(range).toEqual({ from: "2025-02-01", to: "2026-01-31", period: "MONTH" });
});

it("covers five calendar years", () => {
  const range = periodRange("YEARS", new Date("2028-02-29T03:00:00Z"));
  expect(range).toEqual({ from: "2024-01-01", to: "2028-02-29", period: "YEAR" });
});

it("labels days and months", () => {
  expect(pointLabel("2026-03-01", "WEEK")).toBe("01/03");
  expect(pointLabel("2026-03-01", "YEAR")).toBe("03/2026");
  expect(pointLabel("2026-01-01", "YEARS")).toBe("2026");
});
