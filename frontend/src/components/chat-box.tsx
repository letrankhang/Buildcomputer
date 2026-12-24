"use client";

import { type FormEvent, type KeyboardEvent, useId, useState } from "react";
import { Button } from "@/components/ui/button";
import type { components } from "@/lib/api-types";
import { formatDateTime } from "@/lib/format";
import type { Outgoing } from "@/lib/use-outgoing";
import { cn } from "@/lib/utils";

type Message = components["schemas"]["ChatMessage"];

type ChatBoxProps = {
  messages: Message[];
  waiting: Outgoing[];
  fromShop: boolean;
  empty: string;
  onOlder?: () => void;
  onWrite: (content: string) => void;
  onSendAgain: (message: Outgoing) => void;
};

const BUBBLE = "max-w-[85%] rounded-float px-4 py-2 whitespace-pre-line wrap-anywhere";
const MINE = "self-end bg-primary text-on-primary";

export function ChatBox(props: ChatBoxProps) {
  const { messages, waiting, fromShop, empty, onOlder, onWrite, onSendAgain } = props;
  const arrived = new Set(messages.map(({ clientKey }) => clientKey));
  const outgoing = waiting.filter(({ clientKey }) => !arrived.has(clientKey));
  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <div
        role="log"
        aria-label="Tin nhắn"
        tabIndex={0}
        className="flex min-h-0 flex-1 flex-col-reverse overflow-y-auto p-4"
      >
        <div className="mb-auto flex flex-col gap-3">
          {onOlder && (
            <Button size="sm" variant="secondary" className="self-center" onClick={onOlder}>
              Xem tin cũ hơn
            </Button>
          )}
          {messages.length + outgoing.length === 0 && <p className="text-ink-muted">{empty}</p>}
          {messages.map((message) => (
            <div key={message.id} className="flex flex-col">
              <p className={cn(BUBBLE, message.fromShop === fromShop ? MINE : "bg-surface-muted")}>
                {message.content}
              </p>
              <p
                className={cn(
                  "mt-1 text-xs wrap-anywhere text-ink-muted",
                  message.fromShop === fromShop && "text-right",
                )}
              >
                {message.author ? `${message.author}, ` : message.fromShop && "Cửa hàng, "}
                {formatDateTime(message.sentAt)}
              </p>
            </div>
          ))}
          {outgoing.map((message) => (
            <div key={message.clientKey} className="flex flex-col items-end">
              <p className={cn(BUBBLE, MINE)}>{message.content}</p>
              {message.error ? (
                <div className="mt-1 text-right text-sm text-danger">
                  Chưa gửi được: {message.error}.{" "}
                  <Button size="sm" variant="secondary" onClick={() => onSendAgain(message)}>
                    Gửi lại
                  </Button>
                </div>
              ) : (
                <p className="mt-1 text-xs text-ink-muted">Đang gửi…</p>
              )}
            </div>
          ))}
        </div>
      </div>
      <Composer onWrite={onWrite} />
    </div>
  );
}

function Composer({ onWrite }: { onWrite: (content: string) => void }) {
  const id = useId();
  const [draft, setDraft] = useState("");

  function submit(event?: FormEvent) {
    event?.preventDefault();
    if (draft.trim()) {
      onWrite(draft.trim());
      setDraft("");
    }
  }

  function onKeyDown(event: KeyboardEvent) {
    // Why: Enter also ends a word while a Vietnamese keyboard is composing it.
    if (event.key === "Enter" && !event.shiftKey && !event.nativeEvent.isComposing) {
      event.preventDefault();
      submit();
    }
  }

  return (
    <form method="post" onSubmit={submit} className="flex items-end gap-2 border-t border-line p-3">
      <label htmlFor={id} className="sr-only">
        Nhập tin nhắn
      </label>
      <textarea
        id={id}
        rows={2}
        maxLength={2000}
        value={draft}
        placeholder="Nhập tin nhắn"
        onChange={(event) => setDraft(event.target.value)}
        onKeyDown={onKeyDown}
        className="min-w-0 flex-1 resize-none rounded-control border border-line-strong bg-surface px-3.5 py-2 placeholder:text-ink-muted"
      />
      <Button type="submit">Gửi</Button>
    </form>
  );
}
