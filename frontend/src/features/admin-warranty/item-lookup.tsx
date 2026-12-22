"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { LoadError } from "@/components/ui/load-error";
import { WarrantyForm } from "@/components/warranty-form";
import { usePermissions } from "@/lib/session";
import { describeItem, type WarrantyItem } from "@/lib/warranty";
import { findItems, openTicket, warrantyKey } from "./api";

export function ItemLookup({ text }: { text: string }) {
  const items = useQuery({
    queryKey: [...warrantyKey, "items", text],
    queryFn: () => findItems(text),
  });
  return (
    <section aria-label="Sản phẩm đã bán" className="mt-8 max-w-3xl">
      <h2 className="text-xl font-semibold">Sản phẩm đã bán</h2>
      {items.error && <LoadError error={items.error} retry={() => void items.refetch()} />}
      {items.data?.length === 0 && <p className="mt-3">Không tìm thấy sản phẩm nào.</p>}
      <ul className="mt-2">
        {items.data?.map((item) => (
          <li key={item.id} className="border-b border-line py-3">
            <p className="wrap-anywhere">
              {item.name}, đơn {item.orderCode}
            </p>
            <p className="text-sm text-ink-muted wrap-anywhere">{describeItem(item)}</p>
            <ItemAction item={item} />
          </li>
        ))}
      </ul>
    </section>
  );
}

function ItemAction({ item }: { item: WarrantyItem }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const mayProcess = usePermissions().includes("warranty:process");
  if (item.openTicket) {
    return (
      <Link href={`/admin/bao-hanh/${item.openTicket}`} className="mt-2 inline-block underline">
        Mở phiếu đang xử lý
      </Link>
    );
  }
  if (!mayProcess || (!item.returnable && !item.underWarranty)) {
    return null;
  }
  return (
    <Dialog>
      <DialogTrigger asChild>
        <Button size="sm" variant="secondary" className="mt-2">
          Lập phiếu
        </Button>
      </DialogTrigger>
      <DialogContent title="Lập phiếu cho khách" description={item.name}>
        <WarrantyForm
          item={item}
          onSend={async (request) => {
            const { summary } = await openTicket(request);
            void queryClient.invalidateQueries({ queryKey: warrantyKey });
            router.push(`/admin/bao-hanh/${summary.id}`);
          }}
        />
      </DialogContent>
    </Dialog>
  );
}
