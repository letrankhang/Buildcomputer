import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { ApiError } from "./api-error";
import { errorMessage } from "./form-error";

export type Outgoing = { clientKey: string; content: string; error?: string };

const MAX_WAIT = 15_000;

// Why: only these errors can pass by themselves; the key keeps a repeated message from appearing twice.
const mayPass = (error: Error) =>
  error instanceof ApiError && (error.status === 0 || error.status >= 500);

export function useOutgoing(name: string, post: (message: Outgoing) => Promise<unknown>) {
  const [waiting, setWaiting] = useState<Outgoing[]>([]);
  const { mutate } = useMutation({
    mutationFn: post,
    scope: { id: name },
    retry: (count, error) => mayPass(error) && count < 6,
    retryDelay: (count) => Math.min(1_000 * 2 ** count, MAX_WAIT),
  });

  function send(message: Outgoing) {
    const fresh = { clientKey: message.clientKey, content: message.content };
    setWaiting((all) => [...all.filter((each) => each.clientKey !== message.clientKey), fresh]);
    mutate(fresh, {
      onError: (error) =>
        setWaiting((all) =>
          all.map((each) =>
            each.clientKey === message.clientKey ? { ...each, error: errorMessage(error) } : each,
          ),
        ),
    });
  }

  return {
    waiting,
    write: (content: string) => send({ clientKey: newKey(), content }),
    sendAgain: send,
  };
}

// Why: randomUUID is missing on plain HTTP addresses other than localhost.
function newKey(): string {
  const bytes = crypto.getRandomValues(new Uint8Array(16));
  bytes[6] = ((bytes[6] ?? 0) & 0x0f) | 0x40;
  bytes[8] = ((bytes[8] ?? 0) & 0x3f) | 0x80;
  const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, "0")).join("");
  return hex.replace(/^(.{8})(.{4})(.{4})(.{4})(.{12})$/, "$1-$2-$3-$4-$5");
}
