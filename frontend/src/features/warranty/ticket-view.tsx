"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { type ChangeEvent, useId } from "react";
import { FormAlert } from "@/components/ui/form-alert";
import { LoadError } from "@/components/ui/load-error";
import { WarrantyTicketFacts } from "@/components/warranty-ticket";
import { TICKET_KINDS } from "@/lib/warranty";
import { addPhotos } from "./add-photos";
import { getTicket, ticketKey } from "./api";

export function TicketView({ id }: { id: number }) {
  const ticket = useQuery({ queryKey: ticketKey(id), queryFn: () => getTicket(id) });
  if (ticket.error) {
    return <LoadError error={ticket.error} retry={() => void ticket.refetch()} />;
  }
  if (!ticket.data) {
    return <p className="text-ink-muted">Đang tải…</p>;
  }
  const { code, kind, status, orderCode } = ticket.data.summary;
  return (
    <div className="max-w-3xl">
      <Link href="/bao-hanh" className="text-sm underline">
        Tất cả phiếu
      </Link>
      <h1 className="mt-2 display text-[2rem] sm:text-5xl">
        {TICKET_KINDS[kind]} {code}
      </h1>
      <p className="mt-2">
        Đơn hàng{" "}
        <Link href={`/don-hang/${orderCode}`} className="underline">
          {orderCode}
        </Link>
      </p>
      <WarrantyTicketFacts ticket={ticket.data} />
      {(status === "RECEIVED" || status === "PROCESSING") && <MorePhotos id={id} />}
    </div>
  );
}

function MorePhotos({ id }: { id: number }) {
  const inputId = useId();
  const queryClient = useQueryClient();
  const add = useMutation({
    mutationFn: (files: File[]) => addPhotos(id, files),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ticketKey(id) }),
  });

  function choose(event: ChangeEvent<HTMLInputElement>) {
    const files = [...(event.target.files ?? [])];
    event.target.value = "";
    if (files.length > 0) {
      add.mutate(files);
    }
  }

  return (
    <div className="mt-6 flex flex-col gap-1.5">
      <label htmlFor={inputId} className="text-sm font-medium">
        Thêm ảnh
      </label>
      <input
        id={inputId}
        type="file"
        accept="image/jpeg,image/png"
        multiple
        disabled={add.isPending}
        onChange={choose}
      />
      <FormAlert message={add.data?.join(". ") || undefined} />
    </div>
  );
}
