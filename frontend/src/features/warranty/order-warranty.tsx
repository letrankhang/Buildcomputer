"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { LoadError } from "@/components/ui/load-error";
import { toast } from "@/components/ui/toaster";
import { WarrantyForm } from "@/components/warranty-form";
import { describeItem, type WarrantyItem } from "@/lib/warranty";
import { addPhotos } from "./add-photos";
import { getItems, itemsKey, openTicket } from "./api";

export function OrderWarranty({ code }: { code: string }) {
  const items = useQuery({ queryKey: itemsKey(code), queryFn: () => getItems(code) });
  if (items.error) {
    return <LoadError error={items.error} retry={() => void items.refetch()} />;
  }
  if (!items.data?.length) {
    return null;
  }
  return (
    <section aria-label="Bảo hành và đổi trả" className="mt-8 max-w-3xl">
      <h2 className="text-xl font-semibold">Bảo hành và đổi trả</h2>
      <p className="mt-1 text-ink-muted">
        Đổi trả trong 15 ngày khi hàng lỗi do nhà sản xuất hoặc giao sai, cửa hàng chịu phí gửi lại.
      </p>
      <ul className="mt-2">
        {items.data.map((item) => (
          <li key={item.id} className="border-b border-line py-3">
            <p className="wrap-anywhere">{item.name}</p>
            <p className="text-sm text-ink-muted wrap-anywhere">{describeItem(item)}</p>
            <div className="mt-2">
              <ItemAction item={item} />
            </div>
          </li>
        ))}
      </ul>
    </section>
  );
}

function ItemAction({ item }: { item: WarrantyItem }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  if (item.openTicket) {
    return (
      <Link href={`/bao-hanh/${item.openTicket}`} className="underline">
        Xem phiếu đang xử lý
      </Link>
    );
  }
  if (!item.returnable && !item.underWarranty) {
    return null;
  }
  return (
    <Dialog>
      <DialogTrigger asChild>
        <Button
          size="sm"
          variant="secondary"
          aria-label={`Yêu cầu cho ${item.serial ?? item.name}`}
        >
          Yêu cầu bảo hành, đổi trả
        </Button>
      </DialogTrigger>
      <DialogContent title="Yêu cầu bảo hành, đổi trả" description={item.name}>
        <WarrantyForm
          item={item}
          photos
          onSend={async (request, files) => {
            const { summary } = await openTicket(request);
            const failed = await addPhotos(summary.id, files);
            void queryClient.invalidateQueries({ queryKey: ["warranty"] });
            failed.forEach((problem) => toast.error(problem));
            router.push(`/bao-hanh/${summary.id}`);
          }}
        />
      </DialogContent>
    </Dialog>
  );
}
