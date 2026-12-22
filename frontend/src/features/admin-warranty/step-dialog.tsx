"use client";

import { useMutation } from "@tanstack/react-query";
import { type FormEvent, type ReactNode, useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { errorMessage } from "@/lib/form-error";

type StepDialogProps = {
  label: string;
  description: string;
  confirm: string;
  children: ReactNode;
  onConfirm: (form: FormData) => Promise<void>;
};

export function StepDialog({ label, description, confirm, children, onConfirm }: StepDialogProps) {
  const [open, setOpen] = useState(false);
  const step = useMutation({ mutationFn: onConfirm, onSuccess: () => setOpen(false) });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    step.mutate(new FormData(event.currentTarget));
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant="secondary">{label}</Button>
      </DialogTrigger>
      <DialogContent title={label} description={description}>
        <form method="post" onSubmit={submit} className="flex flex-col gap-4">
          {children}
          <FormAlert message={step.error ? errorMessage(step.error) : undefined} />
          <Button type="submit" className="self-start" loading={step.isPending}>
            {confirm}
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}
