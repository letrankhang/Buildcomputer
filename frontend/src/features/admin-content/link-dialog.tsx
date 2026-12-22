"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";

const LINK = /^(?:https?:\/\/|mailto:|\/(?!\/))\S+$/i;

type LinkDialogProps = { href: string; onSave: (url: string) => void };

export function LinkDialog({ href, onSave }: LinkDialogProps) {
  const [open, setOpen] = useState(false);
  const [error, setError] = useState<string>();

  function save(form: HTMLFormElement) {
    const url = String(new FormData(form).get("url")).trim();
    if (url && !LINK.test(url)) {
      setError("Đường dẫn bắt đầu bằng https:// hoặc /");
      return;
    }
    setError(undefined);
    setOpen(false);
    onSave(url);
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button size="sm" variant="ghost" aria-pressed={href !== ""}>
          Đường dẫn
        </Button>
      </DialogTrigger>
      <DialogContent title="Đường dẫn" description="Bôi đen chữ trước. Để trống để bỏ đường dẫn.">
        <form
          method="post"
          noValidate
          className="flex flex-col gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            event.stopPropagation();
            save(event.currentTarget);
          }}
        >
          <Input label="Địa chỉ" name="url" type="url" defaultValue={href} error={error} />
          <Button type="submit" className="self-start">
            Lưu đường dẫn
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}
