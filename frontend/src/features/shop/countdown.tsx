"use client";

import { timeLeft } from "./time-left";
import { useNow } from "./use-now";

export function Countdown({ until }: { until: string }) {
  const now = useNow();
  return <span className="tabular-nums">{now === null ? "" : timeLeft(until, now)}</span>;
}
