"use client";

import { useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { Button } from "@/components/ui/button";
import { ConfirmAction } from "@/components/ui/confirm-action";
import { http } from "@/lib/http";
import { useBuildChange } from "./saved";
import type { BuildCheck } from "./use-build";

type BuyBuildProps = { check: BuildCheck; getId: () => Promise<number> };

export function BuyBuild({ check, getId }: BuyBuildProps) {
  const router = useRouter();
  const queryClient = useQueryClient();
  async function buy(acceptWarnings: boolean) {
    await http.post(`/builds/${await getId()}/add-to-cart`, { acceptWarnings });
    await queryClient.invalidateQueries({ queryKey: ["cart"] });
    router.push("/gio-hang");
  }
  const purchase = useBuildChange(() => buy(false), "Đã thêm cả bộ vào giỏ");
  const label = "Thêm cả bộ vào giỏ";
  if (!check.purchasable) {
    return null;
  }
  if (check.results.length === 0) {
    return (
      <Button loading={purchase.isPending} onClick={() => purchase.mutate(undefined)}>
        {label}
      </Button>
    );
  }
  return (
    <ConfirmAction
      trigger={{ children: label }}
      title="Đọc trước khi mua"
      description={check.results.map(({ message }) => `${message}.`).join(" ")}
      confirm="Tôi đã đọc và vẫn mua"
      onConfirm={() => buy(true)}
    />
  );
}
