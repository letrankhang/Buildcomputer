"use client";

import { keepPreviousData, useQuery, useQueryClient } from "@tanstack/react-query";
import { MessageCircle, X } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useRef, useState } from "react";
import { ChatBox } from "@/components/chat-box";
import { Button } from "@/components/ui/button";
import { LoadError } from "@/components/ui/load-error";
import type { components } from "@/lib/api-types";
import { http } from "@/lib/http";
import { loginPath } from "@/lib/next-path";
import { useSession } from "@/lib/session";
import { useLiveChanges } from "@/lib/use-live-changes";
import { useOutgoing } from "@/lib/use-outgoing";
import { chatKey } from "./chat-key";
import { useMarkRead } from "./use-mark-read";

type ChatThread = components["schemas"]["ChatThread"];

const PAGE = 50;

export function ChatWidget() {
  const [isOpen, setOpen] = useState(false);
  const [size, setSize] = useState(PAGE);
  const [hasMessages, setHasMessages] = useState(false);
  const toggle = useRef<HTMLButtonElement>(null);
  const userId = useSession((session) => session.userId);
  const status = useSession((session) => session.status);
  const refresh = useLiveChanges(chatKey, isOpen || hasMessages);
  const thread = useQuery({
    queryKey: [...chatKey, userId, size],
    queryFn: async () => {
      const { data } = await http.get<ChatThread>("/chat/messages", { params: { size } });
      setHasMessages(data.messages.length > 0);
      return data;
    },
    enabled: status === "authenticated",
    placeholderData: keepPreviousData,
    refetchInterval: isOpen || hasMessages ? refresh : false,
  });
  const unread = status === "authenticated" ? (thread.data?.unread ?? 0) : 0;
  useMarkRead(isOpen && unread > 0 ? thread.data?.messages.at(-1)?.id : undefined);

  function close() {
    setOpen(false);
    toggle.current?.focus();
  }

  return (
    <div
      data-chat
      className="absolute right-4 bottom-full mb-4 flex flex-col items-end gap-3"
      onKeyDown={(event) => event.key === "Escape" && close()}
    >
      {isOpen && (
        <section
          aria-label="Chat với cửa hàng"
          className="flex h-[min(32rem,65dvh)] w-[min(24rem,calc(100vw-2rem))] flex-col overflow-hidden rounded-tile border border-line-strong bg-surface"
        >
          <h2 className="bg-board px-4 py-3 text-lg font-semibold text-on-board">
            Chat với cửa hàng
          </h2>
          {status !== "authenticated" ? (
            <LoginFirst />
          ) : thread.error && !thread.data ? (
            <div className="p-4">
              <LoadError error={thread.error} retry={() => void thread.refetch()} />
            </div>
          ) : (
            <Conversation
              key={userId}
              thread={thread.data}
              onOlder={() => setSize(Math.min(size + PAGE, 1000))}
            />
          )}
        </section>
      )}
      <button
        ref={toggle}
        type="button"
        aria-expanded={isOpen}
        onClick={() => setOpen(!isOpen)}
        className="flex h-12 cursor-pointer items-center gap-2 rounded-control bg-primary px-4 font-medium text-on-primary hover:bg-primary-strong"
      >
        {isOpen ? <X aria-hidden /> : <MessageCircle aria-hidden />}
        {isOpen ? "Đóng chat" : "Chat"}
        {!isOpen && unread > 0 && (
          <span className="rounded-control bg-gold px-1.5 text-sm text-ink">{unread} tin mới</span>
        )}
      </button>
    </div>
  );
}

function Conversation({ thread, onOlder }: { thread?: ChatThread; onOlder: () => void }) {
  const queryClient = useQueryClient();
  const { waiting, write, sendAgain } = useOutgoing("chat", async (message) => {
    await http.post("/chat/messages", message);
    await queryClient.invalidateQueries({ queryKey: chatKey });
  });
  return (
    <ChatBox
      fromShop={false}
      messages={thread?.messages ?? []}
      waiting={waiting}
      empty={
        thread
          ? "Hỏi về sản phẩm, cấu hình hoặc đơn hàng của bạn. Nhân viên trả lời ngay tại đây."
          : "Đang tải…"
      }
      onOlder={thread?.hasOlder ? onOlder : undefined}
      onWrite={write}
      onSendAgain={sendAgain}
    />
  );
}

function LoginFirst() {
  const pathname = usePathname();
  return (
    <div className="flex flex-col items-start gap-4 p-4">
      <p>Đăng nhập để nhân viên biết bạn là ai và bạn xem lại được tin nhắn.</p>
      <Button asChild>
        <Link href={loginPath(pathname)}>Đăng nhập để chat</Link>
      </Button>
      <Link href="/lien-he" className="underline">
        Gửi câu hỏi không cần tài khoản
      </Link>
    </div>
  );
}
