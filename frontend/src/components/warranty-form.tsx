"use client";

import { useMutation } from "@tanstack/react-query";
import { type FormEvent, useId, useState } from "react";
import { errorMessage } from "@/lib/form-error";
import { CAUSES, TICKET_KINDS, type WarrantyItem, type WarrantyRequest } from "@/lib/warranty";
import { Button } from "./ui/button";
import { FormAlert } from "./ui/form-alert";
import { Input } from "./ui/input";
import { Select } from "./ui/select";
import { Textarea } from "./ui/textarea";

type WarrantyFormProps = {
  item: WarrantyItem;
  photos?: boolean;
  onSend: (request: WarrantyRequest, photos: File[]) => Promise<unknown>;
};

export function WarrantyForm({ item, photos = false, onSend }: WarrantyFormProps) {
  const photosId = useId();
  const kinds = (["RETURN", "WARRANTY"] as const).filter((kind) =>
    kind === "RETURN" ? item.returnable : item.underWarranty,
  );
  const [kind, setKind] = useState(kinds[0] ?? "WARRANTY");
  const [missing, setMissing] = useState(false);
  const send = useMutation({
    mutationFn: ({ request, files }: { request: WarrantyRequest; files: File[] }) =>
      onSend(request, files),
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const description = String(form.get("description")).trim();
    setMissing(!description);
    if (description) {
      send.mutate({
        request: {
          itemId: item.id,
          kind,
          cause: kind === "RETURN" ? (form.get("cause") as WarrantyRequest["cause"]) : undefined,
          quantity: Number(form.get("quantity") ?? 1),
          description,
        },
        files: form
          .getAll("photos")
          .filter((file): file is File => file instanceof File && file.size > 0),
      });
    }
  }

  return (
    <form method="post" onSubmit={submit} noValidate className="flex flex-col gap-4">
      <Select
        label="Yêu cầu"
        value={kind}
        onChange={(event) => setKind(event.target.value as typeof kind)}
      >
        {kinds.map((each) => (
          <option key={each} value={each}>
            {TICKET_KINDS[each]}
          </option>
        ))}
      </Select>
      {kind === "RETURN" && (
        <Select label="Lý do đổi trả" name="cause">
          {Object.entries(CAUSES).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </Select>
      )}
      {item.quantity > 1 && (
        <Input
          label={`Số lượng, tối đa ${item.quantity}`}
          name="quantity"
          type="number"
          min={1}
          max={item.quantity}
          defaultValue={1}
        />
      )}
      <Textarea
        label="Mô tả lỗi"
        name="description"
        rows={4}
        maxLength={2000}
        error={missing ? "Hãy mô tả lỗi" : undefined}
      />
      {photos && (
        <div className="flex flex-col gap-1.5">
          <label htmlFor={photosId} className="text-sm font-medium">
            Ảnh chụp lỗi, tối đa 5 ảnh JPEG hoặc PNG
          </label>
          <input id={photosId} name="photos" type="file" accept="image/jpeg,image/png" multiple />
        </div>
      )}
      <FormAlert message={send.error ? errorMessage(send.error) : undefined} />
      <Button type="submit" className="self-start" loading={send.isPending}>
        Gửi yêu cầu
      </Button>
    </form>
  );
}
