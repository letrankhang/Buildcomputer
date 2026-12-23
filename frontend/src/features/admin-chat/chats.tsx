"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Checkbox } from "@/components/ui/checkbox";
import { LoadError } from "@/components/ui/load-error";
import { Pagination } from "@/components/ui/pagination";
import type { components } from "@/lib/api-types";
import { formatDateTime } from "@/lib/format";
import { http } from "@/lib/http";
import { useLiveChanges } from "@/lib/use-live-changes";
import { cn } from "@/lib/utils";
import { chatsKey } from "./chats-key";
import { StaffChat } from "./staff-chat";

type ChatPage = components["schemas"]["PageResponseChatSummary"];

export function Chats() {
  const [filter, setFilter] = useState({ waiting: false, page: 0 });
  const [selected, setSelected] = useState<number>();
  const refetchInterval = useLiveChanges(chatsKey);
  const chats = useQuery({
    queryKey: [...chatsKey, "list", filter],
    queryFn: async () => (await http.get<ChatPage>("/admin/chats", { params: filter })).data,
    placeholderData: keepPreviousData,
    refetchInterval,
  });

  return (
    <>
      <h1 className="mb-4 text-2xl font-semibold">Chat với khách</h1>
      <div className="grid gap-6 lg:grid-cols-[20rem_1fr]">
        <section aria-label="Khách" className={cn(selected && "hidden lg:block")}>
          <Checkbox
            label="Chỉ xem khách đang chờ"
            checked={filter.waiting}
            onChange={(event) => setFilter({ waiting: event.target.checked, page: 0 })}
          />
          {chats.error && <LoadError error={chats.error} retry={() => void chats.refetch()} />}
          {chats.data?.total === 0 && (
            <p className="mt-4">
              {filter.waiting ? "Không có khách nào đang chờ." : "Chưa có khách nào nhắn tin."}
            </p>
          )}
          <ul className="mt-4 flex flex-col gap-2">
            {chats.data?.items.map((chat) => (
              <li key={chat.id}>
                <button
                  type="button"
                  aria-current={chat.id === selected ? "true" : undefined}
                  onClick={() => setSelected(chat.id)}
                  className={cn(
                    "w-full cursor-pointer rounded-panel border border-line p-3 text-left hover:border-primary",
                    chat.id === selected && "border-primary bg-surface-muted",
                  )}
                >
                  <span className="block font-medium wrap-anywhere">{chat.customerName}</span>
                  {chat.waiting && (
                    <span className="my-1 inline-block rounded-control bg-gold px-1.5 text-sm">
                      Đang chờ trả lời
                    </span>
                  )}
                  <span className="block truncate text-sm">{chat.lastMessage}</span>
                  <span className="block text-sm text-ink-muted">
                    {formatDateTime(chat.lastMessageAt)}
                  </span>
                </button>
              </li>
            ))}
          </ul>
          {chats.data && chats.data.total > chats.data.size && (
            <Pagination
              page={filter.page}
              size={chats.data.size}
              total={chats.data.total}
              onChange={(page) => setFilter({ ...filter, page })}
            />
          )}
        </section>
        {selected ? (
          <StaffChat
            key={selected}
            id={selected}
            refetchInterval={refetchInterval}
            onBack={() => setSelected(undefined)}
          />
        ) : (
          <p className="hidden text-ink-muted lg:block">Chọn một khách để đọc và trả lời.</p>
        )}
      </div>
    </>
  );
}
