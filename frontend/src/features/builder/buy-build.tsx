"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { type FormEvent, useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { toast } from "@/components/ui/toaster";
import type { components } from "@/lib/api-types";
import { errorMessage } from "@/lib/form-error";
import { formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { savedKey } from "./saved";
import type { BuildCheck } from "./use-build";

type ShopInfo = components["schemas"]["ShopInfo"];
type BuyBuildProps = { check: BuildCheck; getId: () => Promise<number> };

export function BuyBuild({ check, getId }: BuyBuildProps) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [missing, setMissing] = useState(false);
  const shop = useQuery({
    queryKey: ["shop-info"],
    queryFn: async () => (await http.get<ShopInfo>("/shop-info")).data,
  });
  const purchase = useMutation({
    mutationFn: async (assemble: boolean) =>
      http.post(`/builds/${await getId()}/add-to-cart`, { acceptWarnings: true, assemble }),
    onSuccess: async () => {
      toast.success("Đã thêm cả bộ vào giỏ");
      void queryClient.invalidateQueries({ queryKey: savedKey });
      await queryClient.invalidateQueries({ queryKey: ["cart"] });
      router.push("/gio-hang");
    },
  });
  if (!check.purchasable || shop.isPending) {
    return null;
  }
  const fee = shop.data?.assemblyFee;

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const choice = new FormData(event.currentTarget).get("assemble");
    setMissing(fee !== undefined && choice === null);
    if (fee === undefined || choice !== null) {
      purchase.mutate(choice === "true");
    }
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button>Thêm cả bộ vào giỏ</Button>
      </DialogTrigger>
      <DialogContent
        title="Mua cả bộ"
        description={`Tiền linh kiện ${formatMoney(check.total)}, chưa gồm phí giao hàng.`}
      >
        <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
          {check.results.length > 0 && (
            <div>
              <p className="font-medium">Đọc trước khi mua</p>
              <ul className="mt-1 list-disc pl-5">
                {check.results.map(({ rule, message }) => (
                  <li key={rule}>{message}</li>
                ))}
              </ul>
            </div>
          )}
          {fee !== undefined && (
            <fieldset className="flex flex-col gap-3">
              <legend className="mb-2 font-medium">Bạn cần cửa hàng lắp máy không?</legend>
              <label className="flex cursor-pointer items-center gap-3">
                <input type="radio" name="assemble" value="true" className="size-5" />
                Lắp ráp và kiểm tra, thêm {formatMoney(fee)}
              </label>
              <label className="flex cursor-pointer items-center gap-3">
                <input type="radio" name="assemble" value="false" className="size-5" />
                Chỉ mua linh kiện
              </label>
            </fieldset>
          )}
          <FormAlert
            message={
              missing
                ? "Chọn có lắp ráp hay không"
                : purchase.error
                  ? errorMessage(purchase.error)
                  : undefined
            }
          />
          <Button type="submit" className="self-start" loading={purchase.isPending}>
            {check.results.length > 0 ? "Tôi đã đọc, thêm vào giỏ" : "Thêm vào giỏ"}
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}
