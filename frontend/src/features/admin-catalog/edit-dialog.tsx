"use client";

import { type QueryKey, useQueryClient } from "@tanstack/react-query";
import { type ReactNode, useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { toast } from "@/components/ui/toaster";

type EditDialogProps = {
  title: string;
  description: string;
  editing?: string;
  queryKey: QueryKey;
  children: (onSaved: () => void) => ReactNode;
};

export function EditDialog({ title, description, editing, queryKey, children }: EditDialogProps) {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);

  function saved() {
    setOpen(false);
    toast.success("Đã lưu");
    void queryClient.invalidateQueries({ queryKey });
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        {editing ? (
          <Button variant="secondary" size="sm" aria-label={`Sửa ${editing}`}>
            Sửa
          </Button>
        ) : (
          <Button>{title}</Button>
        )}
      </DialogTrigger>
      <DialogContent title={title} description={description}>
        {children(saved)}
      </DialogContent>
    </Dialog>
  );
}
