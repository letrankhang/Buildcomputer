"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { keepPreviousData, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { type FormEvent, useState } from "react";
import { useForm } from "react-hook-form";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { showApiError } from "@/lib/form-error";
import { usePermissions } from "@/lib/session";
import { getStocks, setThreshold, type Stock, stockKey } from "./api";
import { thresholdSchema } from "./schema";

export function StockList() {
  const router = useRouter();
  const search = useSearchParams();
  const mayWrite = usePermissions().includes("stock:write");
  const filter = {
    q: search.get("q") ?? "",
    low: search.get("low") === "true",
    page: Math.max(0, Number.parseInt(search.get("page") ?? "0", 10) || 0),
  };
  const stocks = useQuery({
    queryKey: [...stockKey, "list", filter],
    queryFn: () => getStocks(filter),
    placeholderData: keepPreviousData,
  });

  function show(q: string, low: boolean, page = 0) {
    const params = new URLSearchParams({ page: String(page) });
    if (q) params.set("q", q);
    if (low) params.set("low", "true");
    router.push(`/admin/kho?${params}`);
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    show(String(form.get("q")).trim(), form.has("low"));
  }

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Tồn kho</h1>
        <Button asChild variant="secondary">
          <Link href="/admin/kho/lich-su">Lịch sử nhập, xuất</Link>
        </Button>
      </div>
      <form
        key={search.toString()}
        method="get"
        role="search"
        onSubmit={submit}
        className="mt-6 flex flex-wrap items-end gap-3"
      >
        <div className="min-w-0 flex-1 basis-60">
          <Input label="Tên hoặc mã SKU" name="q" maxLength={100} defaultValue={filter.q} />
        </div>
        <div className="flex h-11 items-center">
          <Checkbox label="Chỉ hàng sắp hết" name="low" defaultChecked={filter.low} />
        </div>
        <Button type="submit">Tìm</Button>
      </form>

      {stocks.error ? (
        <LoadError error={stocks.error} retry={() => void stocks.refetch()} />
      ) : !stocks.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : stocks.data.items.length === 0 ? (
        <p className="mt-6 text-ink-muted">Không có sản phẩm nào phù hợp.</p>
      ) : (
        <div className="mt-6 overflow-x-auto" tabIndex={0} role="group" aria-label="Danh sách">
          <table className="w-full text-left">
            <thead className="border-b border-line-strong text-sm">
              <tr>
                {["Sản phẩm", "Thực tế", "Đang giữ", "Khả dụng", "Báo khi còn"].map((title) => (
                  <th key={title} scope="col" className="py-2 pr-4 whitespace-nowrap">
                    {title}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {stocks.data.items.map((stock) => (
                <tr key={stock.variantId} className="border-b border-line">
                  <td className="min-w-48 py-3 pr-4">
                    <Link
                      href={`/admin/kho/lich-su?variantId=${stock.variantId}`}
                      className="underline"
                    >
                      {stock.sku}
                    </Link>
                    <p className="text-sm text-ink-muted">
                      {stock.name}
                      {stock.assembledFromParts && ", ghép từ linh kiện"}
                    </p>
                  </td>
                  <td className="py-3 pr-4">{stock.onHand}</td>
                  <td className="py-3 pr-4">{stock.reserved}</td>
                  <td className="py-3 pr-4 whitespace-nowrap">
                    {stock.available}
                    {stock.low && <span className="ml-2 text-sm text-danger">Sắp hết</span>}
                  </td>
                  <td className="py-3 pr-4">
                    {mayWrite && !stock.assembledFromParts ? (
                      <ThresholdDialog stock={stock} />
                    ) : (
                      stock.lowThreshold
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {stocks.data && (
        <Pagination
          page={filter.page}
          size={stocks.data.size}
          total={stocks.data.total}
          onChange={(page) => show(filter.q, filter.low, page)}
        />
      )}
    </>
  );
}

function ThresholdDialog({ stock }: { stock: Stock }) {
  const [open, setOpen] = useState(false);
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button
          variant="secondary"
          size="sm"
          aria-label={`Báo khi ${stock.sku} còn ${stock.lowThreshold}, bấm để đổi`}
        >
          {stock.lowThreshold}
        </Button>
      </DialogTrigger>
      <DialogContent
        title={`Ngưỡng báo của ${stock.sku}`}
        description="Khi số khả dụng bằng hoặc thấp hơn ngưỡng, sản phẩm nằm trong danh sách sắp hết."
      >
        <ThresholdForm stock={stock} onSaved={() => setOpen(false)} />
      </DialogContent>
    </Dialog>
  );
}

function ThresholdForm({ stock, onSaved }: { stock: Stock; onSaved: () => void }) {
  const queryClient = useQueryClient();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm({
    resolver: zodResolver(thresholdSchema),
    defaultValues: { lowThreshold: String(stock.lowThreshold) },
  });
  const submit = handleSubmit(async ({ lowThreshold }) => {
    try {
      await setThreshold(stock.variantId, lowThreshold);
      void queryClient.invalidateQueries({ queryKey: stockKey });
      onSaved();
    } catch (error) {
      showApiError(error, setError, ["lowThreshold"]);
    }
  });
  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Input
        label="Báo khi còn"
        inputMode="numeric"
        error={errors.lowThreshold?.message}
        {...register("lowThreshold")}
      />
      <FormAlert message={errors.root?.message} />
      <Button type="submit" loading={isSubmitting}>
        Lưu
      </Button>
    </form>
  );
}
