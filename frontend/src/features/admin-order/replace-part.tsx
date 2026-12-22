"use client";

import { useMutation } from "@tanstack/react-query";
import { type FormEvent, useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { FormAlert } from "@/components/ui/form-alert";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { errorMessage } from "@/lib/form-error";
import type { Ticket } from "./api";

type ReplacePartProps = {
  goods: Ticket["goods"];
  onReplace: (body: object) => Promise<unknown>;
};

export function ReplacePart({ goods, onReplace }: ReplacePartProps) {
  const [open, setOpen] = useState(false);
  const [chosen, setChosen] = useState(goods[0]?.variantId);
  const [missing, setMissing] = useState<"serial" | "reason">();
  const replace = useMutation({ mutationFn: onReplace, onSuccess: () => setOpen(false) });
  const part = goods.find(({ variantId }) => variantId === chosen);
  const hasSerials = part !== undefined && part.serials.length > 0;

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const text = (name: string) => String(form.get(name) ?? "").trim() || undefined;
    const body = {
      variantId: chosen,
      faultySerial: text("faultySerial"),
      newSerial: text("newSerial"),
      reason: text("reason"),
    };
    const problem = hasSerials && !body.newSerial ? "serial" : body.reason ? undefined : "reason";
    setMissing(problem);
    if (!problem) {
      replace.mutate(body);
    }
  }

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button variant="secondary">Thay linh kiện lỗi</Button>
      </DialogTrigger>
      <DialogContent
        title="Thay linh kiện lỗi"
        description="Kho nhận lại món lỗi, loại khỏi hàng bán và xuất một món cùng loại."
      >
        <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
          <Select
            label="Linh kiện"
            value={chosen}
            onChange={(event) => setChosen(Number(event.target.value))}
          >
            {goods.map(({ variantId, name }) => (
              <option key={variantId} value={variantId}>
                {name}
              </option>
            ))}
          </Select>
          {hasSerials && (
            <>
              <Select label="Serial món lỗi" name="faultySerial">
                {part.serials.map((serial) => (
                  <option key={serial}>{serial}</option>
                ))}
              </Select>
              <Input
                label="Serial món thay"
                name="newSerial"
                maxLength={64}
                autoCapitalize="characters"
                error={missing === "serial" ? "Nhập serial món thay" : undefined}
              />
            </>
          )}
          <Input
            label="Lỗi gặp phải"
            name="reason"
            maxLength={300}
            error={missing === "reason" ? "Nhập lỗi gặp phải" : undefined}
          />
          <FormAlert message={replace.error ? errorMessage(replace.error) : undefined} />
          <Button type="submit" className="self-start" loading={replace.isPending}>
            Thay linh kiện
          </Button>
        </form>
      </DialogContent>
    </Dialog>
  );
}
