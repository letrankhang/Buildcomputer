import type { ReactNode } from "react";
import { Machine } from "./machine";

const EMPTY_CASE = { CASE: 1, MAINBOARD: 1 };

export function EmptyState({ text, children }: { text: string; children?: ReactNode }) {
  return (
    <div className="mt-6 grid max-w-3xl items-center gap-x-10 gap-y-6 rounded-panel bg-surface-muted p-6 sm:grid-cols-[1fr_12rem] sm:p-8">
      <div>
        <p className="text-2xl font-semibold">{text}</p>
        {children && <div className="mt-5 flex flex-wrap gap-3">{children}</div>}
      </div>
      <Machine parts={EMPTY_CASE} className="order-first w-32 sm:order-0 sm:w-full" />
    </div>
  );
}
