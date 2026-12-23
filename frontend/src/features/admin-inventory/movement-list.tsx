"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { formatDateTime } from "@/lib/format";
import { getMovements, stockKey } from "./api";

export function MovementList() {
  const router = useRouter();
  const search = useSearchParams();
  const variantId = search.get("variantId") ?? "";
  const page = Math.max(0, Number.parseInt(search.get("page") ?? "0", 10) || 0);
  const movements = useQuery({
    queryKey: [...stockKey, "movements", variantId, page],
    queryFn: () => getMovements({ variantId, page }),
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <Link href="/admin/kho" className="text-sm underline">
        Tồn kho
      </Link>
      <h1 className="mt-2 text-2xl font-semibold">Lịch sử nhập, xuất</h1>
      {variantId && (
        <Link href="/admin/kho/lich-su" className="mt-2 inline-block text-sm underline">
          Xem mọi sản phẩm
        </Link>
      )}
      {movements.error ? (
        <LoadError error={movements.error} retry={() => void movements.refetch()} />
      ) : !movements.data ? (
        <p className="mt-6 text-ink-muted">Đang tải…</p>
      ) : movements.data.items.length === 0 ? (
        <p className="mt-6 text-ink-muted">Chưa có biến động nào.</p>
      ) : (
        <ul className="mt-6 flex flex-col">
          {movements.data.items.map((movement) => (
            <li key={movement.id} className="border-b border-line py-3">
              <p className="flex flex-wrap justify-between gap-2">
                <span className="font-medium wrap-anywhere">{movement.sku}</span>
                <span>
                  {movement.quantity > 0 ? "+" : ""}
                  {movement.quantity} ({movement.before} → {movement.after})
                </span>
              </p>
              <p className="text-sm wrap-anywhere text-ink-muted">
                <Link href={`/admin/phieu-kho/${movement.documentId}`} className="underline">
                  {movement.documentCode}
                </Link>
                , {movement.warehouse}, {movement.createdBy}, {formatDateTime(movement.createdAt)}
              </p>
            </li>
          ))}
        </ul>
      )}
      {movements.data && (
        <Pagination
          page={page}
          size={movements.data.size}
          total={movements.data.total}
          onChange={(next) =>
            router.push(
              `/admin/kho/lich-su?${new URLSearchParams({ ...(variantId && { variantId }), page: String(next) })}`,
            )
          }
        />
      )}
    </>
  );
}
