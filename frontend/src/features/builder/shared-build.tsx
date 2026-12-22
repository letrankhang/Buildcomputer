"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { Button } from "@/components/ui/button";
import { LoadError } from "@/components/ui/load-error";
import { formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { BuildLines } from "./build-lines";
import { buildPath } from "./build-url";
import type { BuildCheck } from "./use-build";

export function SharedBuild({ code }: { code: string }) {
  const build = useQuery({
    queryKey: ["builder", "shared", code],
    queryFn: async () =>
      (await http.get<BuildCheck>(`/builds/shared/${encodeURIComponent(code)}`)).data,
  });
  if (build.error) {
    return <LoadError error={build.error} retry={() => void build.refetch()} />;
  }
  if (!build.data) {
    return <p className="mt-6 text-ink-muted">Đang tải…</p>;
  }
  return (
    <div className="mt-6 max-w-3xl">
      <BuildLines check={build.data} />
      <p className="mt-3 flex justify-between gap-4 text-lg font-semibold">
        <span>Tổng tiền</span>
        <span>{formatMoney(build.data.total)}</span>
      </p>
      <Button asChild className="mt-4">
        <Link href={buildPath(build.data.items)}>Tạo bản sao</Link>
      </Button>
    </div>
  );
}
