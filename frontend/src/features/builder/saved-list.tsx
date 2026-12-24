"use client";

import { EmptyState } from "@/components/empty-state";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { ConfirmDelete } from "@/components/ui/confirm-delete";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import type { components } from "@/lib/api-types";
import { formatDateTime, formatMoney } from "@/lib/format";
import { http } from "@/lib/http";
import { BuildLines } from "./build-lines";
import { buildPath } from "./build-url";
import { BuyBuild } from "./buy-build";
import { savedKey, type SavedBuild, useBuildChange } from "./saved";

type BuildPage = components["schemas"]["PageResponseSavedBuild"];

export function SavedList() {
  const [page, setPage] = useState(0);
  const builds = useQuery({
    queryKey: [...savedKey, "list", page],
    queryFn: async () => (await http.get<BuildPage>("/builds", { params: { page } })).data,
    placeholderData: keepPreviousData,
  });
  if (builds.error) {
    return <LoadError error={builds.error} retry={() => void builds.refetch()} />;
  }
  if (!builds.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  if (builds.data.total === 0) {
    return (
      <EmptyState text="Bạn chưa lưu cấu hình nào.">
        <Button asChild>
          <Link href="/build-pc">Chọn linh kiện</Link>
        </Button>
      </EmptyState>
    );
  }
  return (
    <>
      <ul className="flex max-w-3xl flex-col gap-8">
        {builds.data.items.map((build) => (
          <SavedRow key={build.id} build={build} />
        ))}
      </ul>
      {builds.data.total > builds.data.size && <Pagination {...builds.data} onChange={setPage} />}
    </>
  );
}

function SavedRow({ build }: { build: SavedBuild }) {
  const { id, name, check, shareCode, priceChanges, updatedAt } = build;
  const share = useBuildChange(() => http.post(`/builds/${id}/share`), "Đã tạo đường dẫn chia sẻ");
  const stop = useBuildChange(() => http.delete(`/builds/${id}/share`), "Đã ngừng chia sẻ");
  const remove = useBuildChange(() => http.delete(`/builds/${id}`), "Đã xóa cấu hình");
  return (
    <li className="rounded-panel bg-surface-muted p-5 sm:p-7">
      <div className="flex flex-wrap justify-between gap-2">
        <h2 className="text-lg font-semibold wrap-anywhere">{name}</h2>
        <span className="text-lg font-semibold">{formatMoney(check.total)}</span>
      </div>
      <p className="text-sm text-ink-muted">Lưu lúc {formatDateTime(updatedAt)}</p>
      <BuildLines check={check} />
      {priceChanges.map((change) => (
        <p key={change.name} className="mt-2 text-sm">
          {change.name} đổi giá từ {formatMoney(change.before)} thành {formatMoney(change.now)}.
        </p>
      ))}
      <div className="mt-4 flex flex-wrap items-center gap-2">
        <BuyBuild check={check} getId={() => Promise.resolve(id)} />
        <Button asChild variant="secondary">
          <Link href={buildPath(check.items, id)}>Mở và sửa</Link>
        </Button>
        {!shareCode && (
          <Button
            variant="secondary"
            loading={share.isPending}
            onClick={() => share.mutate(undefined)}
          >
            Chia sẻ
          </Button>
        )}
        <ConfirmDelete name={name} onDelete={() => remove.mutateAsync(undefined)} />
      </div>
      {shareCode && (
        <div className="mt-3 flex flex-wrap items-center gap-2">
          <Link href={`/cau-hinh/chia-se/${shareCode}`} className="underline">
            Mở trang chia sẻ để lấy đường dẫn
          </Link>
          <Button
            variant="ghost"
            size="sm"
            loading={stop.isPending}
            onClick={() => stop.mutate(undefined)}
          >
            Ngừng chia sẻ
          </Button>
        </div>
      )}
    </li>
  );
}
