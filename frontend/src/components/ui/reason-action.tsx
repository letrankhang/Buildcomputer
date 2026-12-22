"use client";

import { useMutation } from "@tanstack/react-query";
import { type ComponentProps, type FormEvent, useState } from "react";
import { errorMessage } from "@/lib/form-error";
import { Button } from "./button";
import { Dialog, DialogContent, DialogTrigger } from "./dialog";
import { FormAlert } from "./form-alert";
import { Textarea } from "./textarea";

type ReasonActionProps = {
  trigger: ComponentProps<typeof Button>;
  title: string;
  description: string;
  confirm: string;
  label?: string;
  optional?: boolean;
  danger?: boolean;
  onConfirm: (reason: string) => Promise<unknown>;
};

export function ReasonAction(props: ReasonActionProps) {
  const { trigger, title, description, confirm, danger, onConfirm } = props;
  const { label = "Lý do", optional = false } = props;
  const [open, setOpen] = useState(false);
  const [missing, setMissing] = useState(false);
  const action = useMutation({ mutationFn: onConfirm, onSuccess: () => setOpen(false) });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const text = String(new FormData(event.currentTarget).get("reason"))
      .replace(/\s+/g, " ")
      .trim();
    setMissing(!text && !optional);
    if (text || optional) {
      action.mutate(text);
    }
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button {...trigger} />
      </DialogTrigger>
      <DialogContent title={title} description={description}>
        <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-3">
          <Textarea
            label={label}
            name="reason"
            rows={3}
            maxLength={500}
            error={missing ? `Hãy nhập ${label.toLowerCase()}` : undefined}
          />
          <FormAlert message={action.error ? errorMessage(action.error) : undefined} />
          <Button
            type="submit"
            variant={danger ? "danger" : "primary"}
            className="self-start"
            loading={action.isPending}
          >
            {confirm}
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}
