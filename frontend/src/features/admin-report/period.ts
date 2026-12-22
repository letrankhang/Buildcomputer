import { toLocalInput } from "@/lib/format";

export const PERIODS = { WEEK: "7 ngày", MONTH: "30 ngày", YEAR: "12 tháng", YEARS: "5 năm" };
const STEPS = { WEEK: "DAY", MONTH: "DAY", YEAR: "MONTH", YEARS: "YEAR" };
export type Period = keyof typeof PERIODS;

export const isPeriod = (value: string): value is Period => value in PERIODS;

export function periodRange(period: Period, now: Date) {
  const to = toLocalInput(now.toISOString()).slice(0, 10);
  const start = new Date(`${to}T00:00:00Z`);
  if (period === "YEARS") {
    start.setUTCFullYear(start.getUTCFullYear() - 4, 0, 1);
  } else if (period === "YEAR") {
    start.setUTCDate(1);
    start.setUTCMonth(start.getUTCMonth() - 11);
  } else {
    start.setUTCDate(start.getUTCDate() - (period === "WEEK" ? 6 : 29));
  }
  const from = start.toISOString().slice(0, 10);
  return { from, to, period: STEPS[period] };
}

export const pointLabel = (from: string, period: Period) => {
  const [year, month, day] = from.split("-");
  if (period === "YEARS") {
    return `${year}`;
  }
  return period === "YEAR" ? `${month}/${year}` : `${day}/${month}`;
};
