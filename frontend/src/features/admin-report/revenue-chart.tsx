"use client";

import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { formatMoney } from "@/lib/format";

const compact = new Intl.NumberFormat("vi-VN", { notation: "compact", maximumFractionDigits: 1 });
const tick = { fill: "var(--color-ink-muted)", fontSize: 12 };

export type RevenueBar = { label: string; revenue: number; orders: number };

export function RevenueChart({ bars }: { bars: RevenueBar[] }) {
  return (
    <div aria-hidden className="mt-4 h-64">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart
          accessibilityLayer={false}
          data={bars}
          margin={{ top: 8, right: 0, bottom: 0, left: 0 }}
        >
          <CartesianGrid vertical={false} stroke="var(--color-line)" />
          <XAxis dataKey="label" tick={tick} tickLine={false} minTickGap={16} />
          <YAxis
            width={56}
            tick={tick}
            tickLine={false}
            axisLine={false}
            tickFormatter={(value: number) => compact.format(value)}
          />
          <Tooltip
            separator=": "
            itemStyle={{ color: "var(--color-ink)" }}
            cursor={{ fill: "var(--color-surface-muted)" }}
            formatter={(value) => [formatMoney(Number(value)), "Doanh thu"]}
          />
          <Bar
            dataKey="revenue"
            fill="var(--color-primary)"
            maxBarSize={24}
            radius={[4, 4, 0, 0]}
            isAnimationActive={false}
          />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
