"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { type FormEvent, useState } from "react";
import { DownloadButton } from "@/components/download-button";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import type { components } from "@/lib/api-types";
import { formatDateTime, formatMoney, formatNumber } from "@/lib/format";
import { http } from "@/lib/http";
import { NumberTable } from "./number-table";
import { periodRange } from "./period";

type Report = components["schemas"]["BusinessReport"];
type Range = { from: string; to: string };

function thisMonth(): Range {
  const { to } = periodRange("MONTH", new Date());
  return { from: `${to.slice(0, 7)}-01`, to };
}

async function getFile(kind: "xlsx" | "pdf", { from, to }: Range): Promise<Blob> {
  return (
    await http.get<Blob>(`/admin/reports/business.${kind}`, {
      params: { from, to },
      responseType: "blob",
      timeout: 120_000,
    })
  ).data;
}

export function BusinessReport() {
  const [range, setRange] = useState(thisMonth);
  const report = useQuery({
    queryKey: ["admin", "business-report", range],
    queryFn: async () =>
      (await http.get<Report>("/admin/reports/business", { params: range })).data,
    placeholderData: keepPreviousData,
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setRange({ from: String(form.get("from")), to: String(form.get("to")) });
  }

  return (
    <>
      <h1 className="text-2xl font-semibold">Báo cáo kinh doanh</h1>
      <form
        method="get"
        onSubmit={submit}
        className="mt-6 grid max-w-2xl items-end gap-3 sm:grid-cols-[1fr_1fr_auto]"
      >
        <Input label="Từ ngày" name="from" type="date" required defaultValue={range.from} />
        <Input label="Đến ngày" name="to" type="date" required defaultValue={range.to} />
        <Button type="submit">Xem báo cáo</Button>
      </form>
      <div className="mt-4 flex flex-wrap gap-2">
        {(["xlsx", "pdf"] as const).map((kind) => (
          <DownloadButton
            key={kind}
            size="sm"
            label={kind === "xlsx" ? "Tải Excel" : "Tải PDF"}
            fileName={`bao-cao-${range.from}-${range.to}.${kind}`}
            getFile={() => getFile(kind, range)}
          />
        ))}
      </div>
      {report.error ? (
        <LoadError error={report.error} retry={() => void report.refetch()} />
      ) : !report.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : (
        <ReportView report={report.data} />
      )}
    </>
  );
}

function ReportView({ report }: { report: Report }) {
  const { totals, buyers, bestSellers, idle, topCustomers } = report;
  const facts = [
    ["Doanh thu tiền hàng", formatMoney(totals.goods - totals.discounts - totals.refunds)],
    ["Đơn hoàn thành", formatNumber(totals.orders)],
    ["Giảm giá", formatMoney(totals.discounts)],
    ["Đã hoàn tiền", formatMoney(totals.refunds)],
    ["Phí giao hàng đã thu", formatMoney(totals.shippingFees)],
    ["Phí lắp ráp đã thu", formatMoney(totals.assemblyFees)],
    ["Khách mua lần đầu", formatNumber(buyers.firstTime)],
    ["Khách mua lại", formatNumber(buyers.returning)],
  ];
  return (
    <>
      <p className="mt-6 text-sm text-ink-muted">
        Tính theo ngày hoàn thành đơn, giờ Việt Nam. Doanh thu đã trừ giảm giá và tiền hoàn.
      </p>
      <dl className="mt-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        {facts.map(([name, value]) => (
          <div key={name} className="rounded-panel bg-surface-muted p-5 sm:p-7">
            <dt className="text-sm text-ink-muted">{name}</dt>
            <dd className="mt-1 text-xl font-semibold wrap-anywhere">{value}</dd>
          </div>
        ))}
      </dl>
      <NumberTable
        title="Sản phẩm bán chạy"
        empty="Chưa bán được sản phẩm nào trong khoảng này."
        heads={["Sản phẩm", "Số lượng", "Doanh thu"]}
        rows={bestSellers.map(({ sku, name, quantity, revenue }) => [
          `${name} (${sku})`,
          formatNumber(quantity),
          formatMoney(revenue),
        ])}
      />
      <NumberTable
        title="Hàng tồn lâu"
        note="Còn trong kho nhưng không nhập, không xuất trong 60 ngày qua."
        empty="Không có hàng tồn lâu."
        heads={["Sản phẩm", "Số lượng", "Nhập, xuất gần nhất"]}
        rows={idle.map(({ sku, name, quantity, lastMoved }) => [
          `${name} (${sku})`,
          formatNumber(quantity),
          formatDateTime(lastMoved),
        ])}
      />
      <NumberTable
        title="Khách mua nhiều"
        empty="Chưa có khách nào trong khoảng này."
        heads={["Khách", "Số đơn", "Tiền hàng"]}
        rows={topCustomers.map(({ name, email, orders, spent }) => [
          `${name} (${email})`,
          formatNumber(orders),
          formatMoney(spent),
        ])}
      />
    </>
  );
}
