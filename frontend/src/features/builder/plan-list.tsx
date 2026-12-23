"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { LoadError } from "@/components/ui/load-error";
import type { components } from "@/lib/api-types";
import { formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { BuildLines } from "./build-lines";
import { buildPath, SLOTS } from "./build-url";

export type Wish = { purpose: string; budget: number; ramGb: number; storageGb: number };
type BuildPlans = components["schemas"]["BuildPlans"];
type BuildPlan = components["schemas"]["BuildPlan"];

const nameOf = ({ style, focus }: BuildPlan) =>
  ({ BALANCED: "Cân bằng", FOCUSED: `Ưu tiên ${SLOTS[focus].label}`, SAVING: "Tiết kiệm" })[style];

export function PlanList({ wish }: { wish: Wish }) {
  const found = useQuery({
    queryKey: ["builder", "plans", wish],
    queryFn: async () => (await http.post<BuildPlans>("/builder/recommend", wish)).data,
  });
  const plans = found.data?.plans ?? [];
  return (
    <section aria-labelledby="ghep-cho-ban" className="mt-12">
      <h2 id="ghep-cho-ban" className="display text-2xl sm:text-3xl">
        Các bộ ghép cho bạn
      </h2>
      {found.error && <LoadError error={found.error} retry={() => void found.refetch()} />}
      <p role="status" className="mt-2 text-ink-muted">
        {found.isPending && "Đang ghép linh kiện…"}
        {plans.length > 0 && `${plans.length} phương án, đều còn hàng và tương thích.`}
        {found.data && plans.length === 0 && <NoPlan lowest={found.data.lowestTotal} />}
      </p>
      <ul
        aria-label="Phương án"
        className="mt-6 grid grid-cols-[repeat(auto-fit,minmax(min(18rem,100%),1fr))] gap-4"
      >
        {plans.map((plan) => (
          <li
            key={plan.style}
            className="flex max-w-2xl flex-col rounded-tile border border-line p-5"
          >
            <h3 className="display text-xl">{nameOf(plan)}</h3>
            <p className="mt-1 font-display text-2xl font-semibold">
              {formatMoney(plan.check.total)}
            </p>
            <p className="text-sm text-ink-muted">
              Còn dư {formatMoney(wish.budget - plan.check.total)}. Máy dùng khoảng{" "}
              {plan.check.estimatedWatt}W.
            </p>
            <div className="mb-5">
              <BuildLines check={plan.check} />
            </div>
            <Button asChild className="mt-auto">
              <Link
                href={buildPath(plan.check.items)}
                aria-label={`Mở và chỉnh bộ này: ${nameOf(plan)}`}
              >
                Mở và chỉnh bộ này
              </Link>
            </Button>
          </li>
        ))}
      </ul>
    </section>
  );
}

function NoPlan({ lowest }: { lowest?: number }) {
  return (
    <>
      {lowest
        ? `Chưa ghép được bộ nào trong mức này. Theo yêu cầu của bạn, bộ rẻ nhất đang còn hàng là ${formatMoney(lowest)}. `
        : "Kho chưa đủ linh kiện cho yêu cầu này. Thử giảm RAM hoặc ổ SSD. "}
      <Link href="/build-pc" className="text-ink underline">
        Tự chọn linh kiện
      </Link>
    </>
  );
}
