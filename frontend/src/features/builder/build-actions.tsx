"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { type FormEvent, useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { formatDateTime, formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { loginPath } from "@/lib/next-path";
import { usePermissions, useSession } from "@/lib/session";
import { type BuildItem, buildPath } from "./build-url";
import { BuyBuild } from "./buy-build";
import { PURPOSES } from "./purposes";
import { saveBuild, savedKey, type SavedBuild, useBuildChange } from "./saved";
import type { BuildCheck } from "./use-build";

type BuildActionsProps = { items: BuildItem[]; check: BuildCheck; savedId?: number };

export function BuildActions({ items, check, savedId }: BuildActionsProps) {
  const router = useRouter();
  const status = useSession((session) => session.status);
  const staff = usePermissions().includes("product:write");
  const saved = useQuery({
    queryKey: [...savedKey, savedId],
    queryFn: async () => (await http.get<SavedBuild>(`/builds/${savedId}`)).data,
    enabled: status === "authenticated" && savedId !== undefined,
  });

  async function save(name: string) {
    const build = await saveBuild(name, items, saved.data?.id);
    router.replace(buildPath(items, build.id), { scroll: false });
    return build.id;
  }
  const saving = useBuildChange(save, "Đã lưu cấu hình");

  if (items.length === 0 || status === "loading") {
    return null;
  }
  if (status === "anonymous") {
    return (
      <Button asChild variant="secondary" className="mt-4 w-full">
        <Link href={loginPath(buildPath(items, savedId))}>Đăng nhập để lưu hoặc mua cả bộ</Link>
      </Button>
    );
  }
  const defaultName = `Cấu hình ${formatDateTime(new Date().toISOString())}`;
  return (
    <div className="mt-4 flex flex-col items-start gap-2">
      <BuyBuild check={check} getId={() => save(saved.data?.name ?? defaultName)} />
      {saved.data ? (
        <Button
          variant="secondary"
          loading={saving.isPending}
          onClick={() => saving.mutate(saved.data.name)}
        >
          Lưu thay đổi
        </Button>
      ) : (
        <NameDialog
          label="Lưu cấu hình"
          defaultName={defaultName}
          onSave={(name) => saving.mutateAsync(name)}
        />
      )}
      {staff && <SaveTemplate items={items} />}
      {saved.data?.priceChanges.map(({ name, before, now }) => (
        <p key={name} className="text-sm">
          {name} đổi giá từ {formatMoney(before)} thành {formatMoney(now)}.
        </p>
      ))}
    </div>
  );
}

function SaveTemplate({ items }: { items: BuildItem[] }) {
  const create = useBuildChange(
    ({ name, purpose }: { name: string; purpose: string }) =>
      http.post("/admin/build-templates", { name, purpose, items }),
    "Đã thêm cấu hình mẫu",
  );
  return (
    <NameDialog
      label="Lưu thành cấu hình mẫu"
      defaultName=""
      withPurpose
      onSave={(name, purpose) => create.mutateAsync({ name, purpose })}
    />
  );
}

type NameDialogProps = {
  label: string;
  defaultName: string;
  withPurpose?: boolean;
  onSave: (name: string, purpose: string) => Promise<unknown>;
};

function NameDialog({ label, defaultName, withPurpose = false, onSave }: NameDialogProps) {
  const [open, setOpen] = useState(false);
  const [error, setError] = useState<string>();

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const name = String(form.get("name")).trim();
    setError(name ? undefined : "Nhập tên cấu hình");
    if (name) {
      const saved = await onSave(name, String(form.get("purpose"))).then(
        () => true,
        () => false,
      );
      setOpen(!saved);
    }
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant="secondary">{label}</Button>
      </DialogTrigger>
      <DialogContent title={label} description="Đặt tên để dễ tìm lại.">
        <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
          <Input
            label="Tên cấu hình"
            name="name"
            defaultValue={defaultName}
            maxLength={100}
            error={error}
          />
          {withPurpose && (
            <Select label="Nhu cầu" name="purpose">
              {Object.entries(PURPOSES).map(([value, text]) => (
                <option key={value} value={value}>
                  {text}
                </option>
              ))}
            </Select>
          )}
          <Button type="submit" className="self-start">
            Lưu
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}
