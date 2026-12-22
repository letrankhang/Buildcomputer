import type { ComponentProps } from "react";
import { Textarea } from "@/components/ui/textarea";
import type { AdminOrder } from "./api";

type SerialFieldsProps = {
  goods: AdminOrder["goods"];
  field: (index: number) => Omit<ComponentProps<typeof Textarea>, "label">;
};

export function SerialFields({ goods, field }: SerialFieldsProps) {
  return goods.map(({ variantId, name, quantity, warrantyMonths }, index) => (
    <Textarea
      key={variantId}
      label={`Serial ${name} (${quantity} cái${warrantyMonths > 0 ? "" : ", không bắt buộc"})`}
      rows={Math.min(quantity, 4)}
      autoCapitalize="characters"
      {...field(index)}
    />
  ));
}
