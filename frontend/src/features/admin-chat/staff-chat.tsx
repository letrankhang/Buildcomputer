"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { ChatBox } from "@/components/chat-box";
import { Button } from "@/components/ui/button";
import { LoadError } from "@/components/ui/load-error";
import { toast } from "@/components/ui/toaster";
import type { components } from "@/lib/api-types";
import { errorMessage } from "@/lib/form-error";
import { http } from "@/lib/http";
import { useOutgoing } from "@/lib/use-outgoing";
import { chatsKey } from "./chats-key";

type ChatDetail = components["schemas"]["ChatDetail"];
type StaffChatProps = { id: number; refetchInterval: number; onBack: () => void };

const PAGE = 50;

export function StaffChat({ id, refetchInterval, onBack }: StaffChatProps) {
  const queryClient = useQueryClient();
  const [size, setSize] = useState(PAGE);
  const path = `/admin/chats/${id}`;
  const reload = () => queryClient.invalidateQueries({ queryKey: chatsKey });
  const detail = useQuery({
    queryKey: [...chatsKey, "detail", id, size],
    queryFn: async () => (await http.get<ChatDetail>(path, { params: { size } })).data,
    placeholderData: keepPreviousData,
    refetchInterval,
  });
  const take = useMutation({
    mutationFn: () => http.post(`${path}/take`),
    onSuccess: reload,
    onError: (error) => toast.error(errorMessage(error)),
  });
  const { waiting, write, sendAgain } = useOutgoing(`chat-${id}`, async (message) => {
    await http.post(`${path}/messages`, message);
    await reload();
  });

  if (!detail.data) {
    return detail.error ? (
      <LoadError error={detail.error} retry={() => void detail.refetch()} />
    ) : (
      <p className="text-ink-muted">Đang tải…</p>
    );
  }
  const { chat, thread } = detail.data;
  return (
    <section
      aria-labelledby="khach-chat"
      className="flex h-[70dvh] min-w-0 flex-col rounded-panel border border-line"
    >
      <div className="flex flex-wrap items-center gap-3 border-b border-line p-4">
        <Button size="sm" variant="secondary" className="lg:hidden" onClick={onBack}>
          Về danh sách
        </Button>
        <div className="min-w-0 flex-1 basis-48">
          <h2 id="khach-chat" className="text-lg font-semibold wrap-anywhere">
            {chat.customerName}
          </h2>
          <p className="text-sm wrap-anywhere text-ink-muted">{chat.customerEmail}</p>
          <p className="text-sm wrap-anywhere">
            {chat.mine
              ? "Bạn đang phụ trách"
              : chat.assignee
                ? `${chat.assignee} đang phụ trách`
                : "Chưa có ai phụ trách"}
          </p>
        </div>
        {!chat.mine && (
          <Button size="sm" loading={take.isPending} onClick={() => take.mutate()}>
            Nhận trả lời
          </Button>
        )}
      </div>
      <ChatBox
        fromShop
        messages={thread.messages}
        waiting={waiting}
        empty="Chưa có tin nhắn."
        onOlder={thread.hasOlder ? () => setSize(Math.min(size + PAGE, 1000)) : undefined}
        onWrite={write}
        onSendAgain={sendAgain}
      />
    </section>
  );
}
