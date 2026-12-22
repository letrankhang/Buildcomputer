import { describe, expect, it } from "vitest";
import { timeLeft } from "./time-left";

const UNTIL = "2030-01-03T00:00:00Z";
const at = (iso: string) => Date.parse(iso) / 1000;

describe("timeLeft", () => {
  it.each([
    ["2030-01-01T22:58:57Z", "Còn 1 ngày 01:01:03"],
    ["2030-01-02T23:59:59Z", "Còn 00:00:01"],
    [UNTIL, "Đã kết thúc"],
  ])("at %s says %s", (now, text) => {
    expect(timeLeft(UNTIL, at(now))).toBe(text);
  });
});
