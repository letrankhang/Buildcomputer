"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { LoadError } from "@/components/ui/load-error";
import { Select } from "@/components/ui/select";
import type { components } from "@/lib/api-types";
import { formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { isPeriod, type Period, periodRange, PERIODS, pointLabel } from "./period";
import { RevenueChart } from "./revenue-chart";

type Report = components["schemas"]["RevenueReport"];

export function Revenue() {
  const [period, setPeriod] = useState<Period>("MONTH");
  const report = useQuery({
    queryKey: ["admin", "revenue", period],
    queryFn: async () => {
      const params = periodRange(period, new Date());
      const { data } = await http.get<Report>("/admin/reports/revenue", { params });
      const bars = data.points.map((point) => ({
        label: pointLabel(point.from, period),
        revenue: point.revenue,
        orders: point.orders,
      }));
      return { ...data, bars };
    },
    placeholderData: keepPreviousData,
  });

  return (
    <section aria-labelledby="doanh-thu" className="mt-10">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <h2 id="doanh-thu" className="text-xl font-semibold">
          Doanh thu
        </h2>
        <Select
          label="Khoảng thời gian"
          value={period}
          onChange={({ target }) => isPeriod(target.value) && setPeriod(target.value)}
        >
          {Object.entries(PERIODS).map(([value, name]) => (
            <option key={value} value={value}>
              {name}
            </option>
          ))}
        </Select>
      </div>
      <p className="mt-1 text-sm text-ink-muted">
        Tiền hàng của đơn hoàn thành, tính theo ngày hoàn thành, không gồm phí giao hàng.
      </p>
      {report.error ? (
        <LoadError error={report.error} retry={() => void report.refetch()} />
      ) : !report.data ? (
        <p className="mt-4 text-ink-muted">Đang tải…</p>
      ) : (
        <>
          <p className="mt-3">
            <span className="text-2xl font-semibold">{formatMoney(report.data.revenue)}</span> từ{" "}
            {report.data.orders} đơn
          </p>
          <RevenueChart bars={report.data.bars} />
          <details className="mt-3">
            <summary className="w-fit cursor-pointer underline">Xem bảng số liệu</summary>
            <table className="mt-2 w-full max-w-lg text-left">
              <thead className="border-b border-line-strong text-sm">
                <tr>
                  <th scope="col" className="py-2">
                    Thời gian
                  </th>
                  <th scope="col" className="py-2 text-right">
                    Đơn
                  </th>
                  <th scope="col" className="py-2 text-right">
                    Doanh thu
                  </th>
                </tr>
              </thead>
              <tbody className="tabular-nums">
                {report.data.bars.map((bar) => (
                  <tr key={bar.label} className="border-b border-line">
                    <td className="py-2">{bar.label}</td>
                    <td className="py-2 text-right">{bar.orders}</td>
                    <td className="py-2 text-right">{formatMoney(bar.revenue)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </details>
        </>
      )}
    </section>
  );
}
