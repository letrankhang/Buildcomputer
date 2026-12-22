"use client";

import { X } from "lucide-react";
import { Dialog as Primitive } from "radix-ui";
import type { ReactNode } from "react";

export const Dialog = Primitive.Root;
export const DialogTrigger = Primitive.Trigger;
export const DialogClose = Primitive.Close;

type DialogContentProps = {
  title: string;
  description?: string;
  children?: ReactNode;
};

export function DialogContent({ title, description, children }: DialogContentProps) {
  return (
    <Primitive.Portal>
      <Primitive.Overlay className="fixed inset-0 z-40 bg-black/50" />
      <Primitive.Content
        // Why: Radix warns about a missing description unless this is set explicitly.
        {...(description ? {} : { "aria-describedby": undefined })}
        className="fixed top-1/2 left-1/2 z-50 max-h-[85dvh] w-[calc(100%-2rem)] max-w-lg -translate-x-1/2 -translate-y-1/2 overflow-y-auto rounded-panel bg-surface p-6 shadow-xl"
      >
        <Primitive.Title className="pr-10 text-lg font-semibold">{title}</Primitive.Title>
        {description && (
          <Primitive.Description className="mt-1 text-ink-muted">
            {description}
          </Primitive.Description>
        )}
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
