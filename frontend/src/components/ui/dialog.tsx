"use client";

import { X } from "lucide-react";
import { Dialog as Primitive } from "radix-ui";
import { type ReactNode, useRef } from "react";

export const Dialog = Primitive.Root;
export const DialogTrigger = Primitive.Trigger;
export const DialogClose = Primitive.Close;

type DialogContentProps = {
  title: string;
  description: string;
  children?: ReactNode;
};

export function DialogContent({ title, description, children }: DialogContentProps) {
  const opener = useRef<Element>(null);

  // Why: Radix only gives the focus back to a DialogTrigger, and some dialogs have none.
  function returnFocus(event: Event) {
    if (opener.current instanceof HTMLElement && opener.current !== document.body) {
      event.preventDefault();
      opener.current.focus();
    }
  }

  return (
    <Primitive.Portal>
      <Primitive.Overlay className="fixed inset-0 z-40 bg-black/50" />
      <Primitive.Content
        onOpenAutoFocus={() => {
          opener.current = document.activeElement;
        }}
        onCloseAutoFocus={returnFocus}
        className="fixed top-1/2 left-1/2 z-50 max-h-[85dvh] w-[calc(100%-2rem)] max-w-lg -translate-x-1/2 -translate-y-1/2 overflow-y-auto rounded-panel bg-surface p-6 shadow-xl"
      >
        <Primitive.Title className="pr-10 text-lg font-semibold">{title}</Primitive.Title>
        <Primitive.Description className="mt-1 text-ink-muted">{description}</Primitive.Description>
        <div className="mt-5">{children}</div>
        <Primitive.Close
          aria-label="Đóng"
          className="absolute top-4 right-4 grid size-9 cursor-pointer place-items-center rounded-control hover:bg-surface-muted"
        >
          <X aria-hidden className="size-5" />
        </Primitive.Close>
      </Primitive.Content>
    </Primitive.Portal>
  );
}
