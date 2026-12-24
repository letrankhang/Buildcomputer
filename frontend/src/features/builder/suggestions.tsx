"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { type FormEvent, useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import { Select } from "@/components/ui/select";
import { formatMoney } from "@/lib/format";
import { priceField } from "@/lib/fields";
import { http } from "@/lib/http";
import { BuildLines } from "./build-lines";
import { buildPath } from "./build-url";
import { PlanList, type Wish } from "./plan-list";
import { type BuildTemplate, PURPOSES } from "./purposes";

const RAM = [8, 16, 32, 64];
const STORAGE = { 240: "240 GB", 500: "500 GB", 1000: "1 TB", 2000: "2 TB" };

export function Suggestions() {
  const [wish, setWish] = useState<Wish>();
  const [error, setError] = useState<string>();
  const found = useQuery({
    queryKey: ["builder", "suggestions", wish],
    queryFn: async () =>
      (
        await http.get<BuildTemplate[]>("/builder/suggestions", {
          params: { purpose: wish?.purpose, budget: wish?.budget },
        })
      ).data,
    enabled: wish !== undefined,
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const budget = priceField(1).safeParse(form.get("budget"));
    setError(budget.error?.issues[0]?.message);
    if (budget.success) {
      setWish({
        purpose: String(form.get("purpose")),
        budget: budget.data,
        ramGb: Number(form.get("ramGb")),
        storageGb: Number(form.get("storageGb")),
      });
    }
  }

  return (
    <>
      <form
        method="post"
        onSubmit={submit}
        noValidate
        className="mt-6 flex max-w-md flex-col gap-4"
      >
        <Select label="Bạn dùng máy để làm gì?" name="purpose">
          {Object.entries(PURPOSES).map(([value, text]) => (
            <option key={value} value={value}>
              {text}
            </option>
          ))}
        </Select>
        <Input
          label="Ngân sách (đồng)"
          name="budget"
          inputMode="numeric"
          placeholder="20.000.000"
          error={error}
        />
        <div className="grid gap-4 sm:grid-cols-2">
          <Select label="RAM ít nhất" name="ramGb" defaultValue="16">
            {RAM.map((size) => (
              <option key={size} value={size}>
                {size} GB
              </option>
            ))}
          </Select>
          <Select label="Ổ SSD ít nhất" name="storageGb" defaultValue="500">
            {Object.entries(STORAGE).map(([size, text]) => (
              <option key={size} value={size}>
                {text}
              </option>
            ))}
          </Select>
        </div>
        <Button type="submit" className="self-start" loading={found.isFetching}>
          Tìm cấu hình
        </Button>
      </form>
      {wish && <PlanList wish={wish} />}
      {found.data && <h2 className="display mt-12 text-2xl sm:text-3xl">Bộ cửa hàng ghép sẵn</h2>}
      {found.error && <LoadError error={found.error} retry={() => void found.refetch()} />}
      <div role="status">
        {found.data?.length === 0 && (
          <p className="mt-6">Chưa có cấu hình mẫu nào còn hàng trong mức này.</p>
        )}
      </div>
      <ul aria-label="Bộ cửa hàng ghép sẵn" className="mt-6 flex max-w-3xl flex-col gap-6">
        {found.data?.map(({ id, name, check }) => (
          <li key={id} className="rounded-panel bg-surface-muted p-5 sm:p-7">
            <div className="flex flex-wrap justify-between gap-2">
              <h3 className="text-lg font-semibold wrap-anywhere">{name}</h3>
              <span className="text-lg font-semibold">{formatMoney(check.total)}</span>
            </div>
            <BuildLines check={check} />
            <Button asChild className="mt-4">
              <Link href={buildPath(check.items)}>Dùng cấu hình này</Link>
            </Button>
          </li>
        ))}
      </ul>
    </>
  );
}
