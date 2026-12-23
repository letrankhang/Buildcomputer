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
import { type BuildTemplate, PURPOSES } from "./purposes";

type Wish = { purpose: string; budget: number };

export function Suggestions() {
  const [wish, setWish] = useState<Wish>();
  const [error, setError] = useState<string>();
  const found = useQuery({
    queryKey: ["builder", "suggestions", wish],
    queryFn: async () =>
      (await http.get<BuildTemplate[]>("/builder/suggestions", { params: wish })).data,
    enabled: wish !== undefined,
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const budget = priceField(1).safeParse(form.get("budget"));
    setError(budget.error?.issues[0]?.message);
    if (budget.success) {
      setWish({ purpose: String(form.get("purpose")), budget: budget.data });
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
        <Button type="submit" className="self-start" loading={found.isFetching}>
          Tìm cấu hình
        </Button>
      </form>
      {found.error && <LoadError error={found.error} retry={() => void found.refetch()} />}
      <div role="status">
        {found.data?.length === 0 && (
          <p className="mt-6">
            Chưa có cấu hình mẫu nào còn hàng trong mức này.{" "}
            <Link href="/build-pc" className="underline">
              Tự chọn linh kiện
            </Link>
          </p>
        )}
      </div>
      <ul className="mt-6 flex max-w-3xl flex-col gap-6">
        {found.data?.map(({ id, name, check }) => (
          <li key={id} className="rounded-panel bg-surface-muted p-5">
            <div className="flex flex-wrap justify-between gap-2">
              <h2 className="text-lg font-semibold wrap-anywhere">{name}</h2>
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
