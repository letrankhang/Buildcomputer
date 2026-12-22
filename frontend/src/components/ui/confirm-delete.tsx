"use client";

import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { errorMessage } from "@/lib/form-error";
import { Button } from "./button";
import { Dialog, DialogContent, DialogTrigger } from "./dialog";
import { FormAlert } from "./form-alert";

type ConfirmDeleteProps = {
  name: string;
  onDelete: () => Promise<unknown>;
};

export function ConfirmDelete({ name, onDelete }: ConfirmDeleteProps) {
  const [open, setOpen] = useState(false);
  const remove = useMutation({ mutationFn: onDelete, onSuccess: () => setOpen(false) });
  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant="ghost" size="sm" aria-label={`Xóa ${name}`}>
          Xóa
        </Button>
      </DialogTrigger>
      <DialogContent title={`Xóa ${name}?`} description="Không thể hoàn tác.">
        <FormAlert message={remove.error ? errorMessage(remove.error) : undefined} />
        <Button
          variant="danger"
          className="mt-3"
          loading={remove.isPending}
          onClick={() => remove.mutate()}
        >
          Đồng ý xóa
        </Button>
      </DialogContent>
    </Dialog>
  );
}
