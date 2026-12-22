"use client";

import { useMutation } from "@tanstack/react-query";
import { type ComponentProps, useState } from "react";
import { errorMessage } from "@/lib/form-error";
import { Button } from "./button";
import { Dialog, DialogContent, DialogTrigger } from "./dialog";
import { FormAlert } from "./form-alert";

type ConfirmActionProps = {
  trigger: ComponentProps<typeof Button>;
  title: string;
  description: string;
  confirm: string;
  danger?: boolean;
  onConfirm: () => Promise<unknown>;
};

export function ConfirmAction(props: ConfirmActionProps) {
  const { trigger, title, description, confirm, danger, onConfirm } = props;
  const [open, setOpen] = useState(false);
  const action = useMutation({ mutationFn: onConfirm, onSuccess: () => setOpen(false) });
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button {...trigger} />
      </DialogTrigger>
      <DialogContent title={title} description={description}>
        <FormAlert message={action.error ? errorMessage(action.error) : undefined} />
        <Button
          variant={danger ? "danger" : "primary"}
          className="mt-3"
          loading={action.isPending}
          onClick={() => action.mutate()}
        >
          {confirm}
        </Button>
      </DialogContent>
    </Dialog>
  );
}
