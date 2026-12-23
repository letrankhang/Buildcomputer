import { z } from "zod";
import { textField } from "@/lib/fields";
import type { AdminOrder } from "./api";

type Goods = AdminOrder["goods"];

const lines = z.array(
  z
    .object({
      variantId: z.number(),
      needed: z.number(),
      required: z.boolean(),
      serials: z.string().transform((text) => text.split(/[\s,;]+/).filter(Boolean)),
    })
    .superRefine(({ serials, needed, required }, context) => {
      const message =
        new Set(serials.map((serial) => serial.toUpperCase())).size < serials.length
          ? "Có serial bị nhập hai lần"
          : serials.length > needed || (required && serials.length < needed)
            ? `Cần ${needed} serial, đang có ${serials.length}`
            : undefined;
      if (message) {
        context.addIssue({ code: "custom", path: ["serials"], message });
      }
    }),
);

export const serialsSchema = z.object({ lines });

export const trackingSchema = z.object({
  carrier: textField("Nhập đơn vị vận chuyển", 100),
  trackingCode: textField("Nhập mã vận đơn", 100),
});

export const BY_HAND = "";

export const shipSchema = z
  .object({ provider: z.string(), carrier: z.string(), trackingCode: z.string(), lines })
  .superRefine(({ provider, ...typed }, context) => {
    if (provider === BY_HAND) {
      for (const { path, message } of trackingSchema.safeParse(typed).error?.issues ?? []) {
        context.addIssue({ code: "custom", path, message });
      }
    }
  })
  .transform(({ provider, carrier, trackingCode, lines: filled }) => ({
    ...(provider === BY_HAND ? { tracking: { carrier, trackingCode } } : { provider }),
    serials: toSerials(filled),
  }));

export const toLines = (goods: Goods) =>
  goods.map(({ variantId, quantity, warrantyMonths }) => ({
    variantId,
    needed: quantity,
    required: warrantyMonths > 0,
    serials: "",
  }));

export const toSerials = (filled: z.output<typeof lines>) =>
  Object.fromEntries(filled.map(({ variantId, serials }) => [variantId, serials]));
