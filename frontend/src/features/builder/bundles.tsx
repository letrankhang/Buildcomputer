"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { type FormEvent, useState } from "react";
import { Button } from "@/components/ui/button";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { LoadError } from "@/components/ui/load-error";
import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";
import type { BuildTemplate } from "./purposes";
import { useBuildChange } from "./saved";

type Bundle = components["schemas"]["BundleResponse"];

const PATH = "/admin/bundles";
const bundlesKey = ["admin", "bundles"];

export function Bundles() {
  const queryClient = useQueryClient();
  const bundles = useQuery({
    queryKey: bundlesKey,
    queryFn: async () => (await http.get<Bundle[]>(PATH)).data,
  });
  if (bundles.error) {
    return <LoadError error={bundles.error} retry={() => void bundles.refetch()} />;
  }
  return (
    <section className="mt-12 max-w-3xl">
      <h2 className="text-xl font-semibold">PC bộ ghép từ linh kiện</h2>
      <p className="mt-2 text-ink-muted">
        Mẫu PC ở đây không có tồn riêng: số bộ bán được tính theo linh kiện còn hàng, đơn mua sẽ có
        phiếu lắp ráp. Bấm Dùng cho PC bộ ở một cấu hình mẫu để thêm.
      </p>
      {bundles.data?.length === 0 && <p className="mt-4">Chưa có mẫu nào.</p>}
      <ul className="mt-4 flex flex-col gap-4">
        {bundles.data?.map(({ variantId, sku, name, available, components: parts }) => (
          <li key={variantId} className="rounded-panel bg-surface-muted p-5 sm:p-7">
            <h3 className="font-semibold wrap-anywhere">
              {sku}, {name}
            </h3>
            <p>Bán được {available} bộ</p>
            <p className="mt-1 text-sm wrap-anywhere text-ink-muted">
              {parts.map((part) => `${part.name} x ${part.quantity}`).join(", ")}
            </p>
            <div className="mt-3">
              <ConfirmDelete
                name={`cách ghép của ${sku}`}
                onDelete={() =>
                  http
                    .delete(`${PATH}/${variantId}`)
                    .then(() => queryClient.invalidateQueries({ queryKey: bundlesKey }))
                }
              />
            </div>
          </li>
        ))}
      </ul>
    </section>
  );
}

export function UseForBundle({ template }: { template: BuildTemplate }) {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [missing, setMissing] = useState(false);
  const define = useBuildChange(async (sku: string) => {
    await http.post(`/admin/build-templates/${template.id}/bundle`, { sku });
    setOpen(false);
    await queryClient.invalidateQueries({ queryKey: bundlesKey });
  }, "Đã lưu cách ghép PC bộ");

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const sku = String(new FormData(event.currentTarget).get("sku")).trim();
    setMissing(!sku);
    if (sku) {
      define.mutate(sku);
    }
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant="secondary" size="sm">
          Dùng cho PC bộ
        </Button>
      </DialogTrigger>
      <DialogContent
        title="Dùng cho PC bộ"
        description={`PC bộ sẽ gồm các linh kiện của ${template.name}. Sửa mẫu về sau không đổi PC bộ này.`}
      >
        <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
          <Input
            label="Mã SKU của PC bộ"
            name="sku"
            maxLength={64}
            error={missing ? "Nhập mã SKU" : undefined}
          />
          <Button type="submit" className="self-start" loading={define.isPending}>
            Lưu cách ghép
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}
