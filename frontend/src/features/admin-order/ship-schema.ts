import { z } from "zod";
import { textField } from "@/lib/fields";

export const shipSchema = z.object({
  carrier: textField("Nhập đơn vị vận chuyển", 100),
  trackingCode: textField("Nhập mã vận đơn", 100),
  lines: z.array(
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
  ),
});
