"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { LoadError } from "@/components/ui/load-error";
import { formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { BuildLines } from "./build-lines";
import { Bundles, UseForBundle } from "./bundles";
import { type BuildTemplate, PURPOSES } from "./purposes";
import { templatesKey, useBuildChange } from "./saved";

const PATH = "/admin/build-templates";

export function Templates() {
  const templates = useQuery({
    queryKey: templatesKey,
    queryFn: async () => (await http.get<BuildTemplate[]>(PATH)).data,
  });
  if (templates.error) {
    return <LoadError error={templates.error} retry={() => void templates.refetch()} />;
  }
  return (
    <>
      <h1 className="text-2xl font-semibold">Cấu hình mẫu</h1>
      <p className="mt-2 max-w-2xl text-ink-muted">
        Khách chỉ được gợi ý mẫu đang hiện, còn đủ hàng và không vượt ngân sách. Thêm mẫu: mở{" "}
        <Link href="/build-pc" className="underline">
          Build PC
        </Link>
        , chọn đủ linh kiện rồi bấm Lưu thành cấu hình mẫu.
      </p>
      {templates.data?.length === 0 && <p className="mt-6">Chưa có cấu hình mẫu nào.</p>}
      <ul className="mt-6 flex max-w-3xl flex-col gap-6">
        {templates.data?.map((template) => (
          <TemplateRow key={template.id} template={template} />
        ))}
      </ul>
      <Bundles />
    </>
  );
}

function TemplateRow({ template }: { template: BuildTemplate }) {
  const queryClient = useQueryClient();
  const { id, name, purpose, active, check } = template;
  const reload = () => queryClient.invalidateQueries({ queryKey: templatesKey });
  const toggle = useBuildChange(async () => {
    await http.put(`${PATH}/${id}`, { name, purpose, active: !active });
    await reload();
  }, "Đã lưu cấu hình mẫu");
  return (
    <li className="rounded-panel bg-surface-muted p-5 sm:p-7">
      <h2 className="text-lg font-semibold wrap-anywhere">{name}</h2>
      <p className="text-sm text-ink-muted">
        {PURPOSES[purpose]}, {formatMoney(check.total)}, {active ? "đang hiện" : "đang ẩn"}
        {active && !check.purchasable && ", chưa gợi ý được vì có món thiếu hàng hoặc không khớp"}
      </p>
      <BuildLines check={check} />
      <div className="mt-3 flex flex-wrap gap-2">
        <Button
          variant="secondary"
          size="sm"
          loading={toggle.isPending}
          onClick={() => toggle.mutate(undefined)}
        >
          {active ? "Ẩn" : "Hiện"} mẫu
        </Button>
        <UseForBundle template={template} />
        <ConfirmDelete name={name} onDelete={() => http.delete(`${PATH}/${id}`).then(reload)} />
      </div>
    </li>
  );
}
