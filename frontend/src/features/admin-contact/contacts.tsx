"use client";

import { keepPreviousData, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { Checkbox } from "@/components/ui/checkbox";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import { ReasonAction } from "@/components/ui/reason-action";
import type { components } from "@/lib/api-types";
import { formatDateTime } from "@/lib/format";
import { http } from "@/lib/http";

type ContactPage = components["schemas"]["PageResponseContactMessage"];

const contactsKey = ["admin", "contacts"];

export function Contacts() {
  const queryClient = useQueryClient();
  const [filter, setFilter] = useState({ handled: false, page: 0 });
  const contacts = useQuery({
    queryKey: [...contactsKey, filter],
    queryFn: async () => (await http.get<ContactPage>("/admin/contacts", { params: filter })).data,
    placeholderData: keepPreviousData,
  });

  async function handle(id: number, note: string) {
    try {
      await http.post(`/admin/contacts/${id}/handled`, { note });
    } finally {
      await queryClient.invalidateQueries({ queryKey: contactsKey });
    }
  }

  return (
    <div className="max-w-3xl">
      <h1 className="mb-4 text-2xl font-semibold">Liên hệ của khách</h1>
      <Checkbox
        label="Xem liên hệ đã xử lý"
        checked={filter.handled}
        onChange={(event) => setFilter({ handled: event.target.checked, page: 0 })}
      />
      {contacts.error && <LoadError error={contacts.error} retry={() => void contacts.refetch()} />}
      {contacts.data?.total === 0 && <p className="mt-6">Không có liên hệ nào.</p>}
      <ul className="mt-6 flex flex-col gap-4">
        {contacts.data?.items.map((message) => (
          <li key={message.id} className="rounded-panel bg-surface-muted p-5 sm:p-7">
            <h2 className="font-semibold wrap-anywhere">{message.name}</h2>
            <p className="text-sm text-ink-muted">{formatDateTime(message.createdAt)}</p>
            <p className="flex flex-wrap gap-x-4">
              <a href={`mailto:${message.email}`} className="wrap-anywhere underline">
                {message.email}
              </a>
              {message.phone && (
                <a href={`tel:${message.phone.replace(/[^\d+]/g, "")}`} className="underline">
                  {message.phone}
                </a>
              )}
            </p>
            <p className="mt-2 whitespace-pre-line wrap-anywhere">{message.content}</p>
            {message.handledBy ? (
              <p className="mt-3 text-sm wrap-anywhere">
                {message.handledBy} đã xử lý: {message.note}
              </p>
            ) : (
              <div className="mt-3">
                <ReasonAction
                  trigger={{ size: "sm", variant: "secondary", children: "Đã xử lý" }}
                  title={`Đã trả lời ${message.name}?`}
                  description="Trả lời khách qua email hoặc điện thoại trước, rồi ghi lại ở đây."
                  label="Kết quả"
                  confirm="Lưu kết quả"
                  onConfirm={(note) => handle(message.id, note)}
                />
              </div>
            )}
          </li>
        ))}
      </ul>
      {contacts.data && contacts.data.total > 0 && (
        <Pagination
          page={filter.page}
          size={contacts.data.size}
          total={contacts.data.total}
          onChange={(page) => setFilter({ ...filter, page })}
        />
      )}
    </div>
  );
}
