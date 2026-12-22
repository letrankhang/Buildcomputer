import { z } from "zod";
import type { components } from "@/lib/api-types";
import { priceField, textField, wholeNumberField } from "@/lib/fields";
import { fromLocalInput } from "@/lib/format";

type Schemas = components["schemas"];
export type Kind = "coupons" | "flash-sales" | "combos";
export type PromotionBody =
  Schemas["CouponRequest"] | Schemas["FlashSaleRequest"] | Schemas["ComboRequest"];

const formValues = z.object({
  name: z.string(),
  startsAt: z.string(),
  endsAt: z.string(),
  active: z.boolean(),
  code: z.string(),
  percent: z.string(),
  amount: z.string(),
  maxDiscount: z.string(),
  minOrder: z.string(),
  scope: z.enum(["ORDER", "PRODUCT", "CATEGORY"]),
  targets: z.string(),
  totalUses: z.string(),
  usesPerCustomer: z.string(),
  discount: z.string(),
  items: z.array(z.object({ sku: z.string(), price: z.string(), quantity: z.string() })),
});

export type PromotionValues = z.input<typeof formValues>;

const dateTime = (missing: string) => z.string().min(1, missing).transform(fromLocalInput);
const orNothing = <T>(field: z.ZodType<T, string>) =>
  z.union([
    z
      .string()
      .trim()
      .length(0)
      .transform(() => undefined),
    field,
  ]);
const optionalNumber = (field: z.ZodType<number, string>) =>
  z.string().transform((text, context) => {
    const parsed = orNothing(field).safeParse(text);
    if (parsed.success) {
      return parsed.data;
    }
    context.addIssue({
      code: "custom",
      message: field.safeParse(text).error?.issues[0]?.message ?? "Giá trị chưa đúng",
    });
    return z.NEVER;
  });

const schedule = {
  name: textField("Nhập tên chương trình", 150),
  startsAt: dateTime("Chọn thời gian bắt đầu"),
  endsAt: dateTime("Chọn thời gian kết thúc"),
  active: z.boolean(),
};
const endsLater = {
  check: ({ startsAt, endsAt }: { startsAt: string; endsAt: string }) => startsAt < endsAt,
  message: { path: ["endsAt"], error: "Thời gian kết thúc phải sau thời gian bắt đầu" },
};
const sku = textField("Nhập mã SKU", 64);

const BODIES: Record<Kind, z.ZodType<PromotionBody>> = {
  coupons: z
    .object({
      ...schedule,
      code: z
        .string()
        .trim()
        .regex(/^[A-Za-z0-9-]{3,32}$/, "Mã gồm 3 đến 32 chữ không dấu, số hoặc gạch ngang"),
      percent: optionalNumber(wholeNumberField(1, 100)),
      amount: optionalNumber(priceField(1)),
      maxDiscount: optionalNumber(priceField(1)),
      minOrder: optionalNumber(priceField(0)),
      scope: z.enum(["ORDER", "PRODUCT", "CATEGORY"]),
      targets: z.string().transform((text) =>
        text
          .split(/[,\n]/)
          .map((each) => each.trim())
          .filter(Boolean),
      ),
      totalUses: optionalNumber(wholeNumberField(1, 1_000_000)),
      usesPerCustomer: optionalNumber(wholeNumberField(1, 1000)),
    })
    .refine(endsLater.check, endsLater.message)
    .refine(({ percent, amount }) => (percent === undefined) !== (amount === undefined), {
      path: ["percent"],
      error: "Nhập phần trăm giảm hoặc số tiền giảm, không nhập cả hai",
    })
    .refine(({ scope, targets }) => scope === "ORDER" || targets.length > 0, {
      path: ["targets"],
      error: "Nhập ít nhất một mã",
    })
    .transform(({ name, startsAt, endsAt, active, minOrder = 0, scope, targets, ...rest }) => ({
      schedule: { name, startsAt, endsAt, active },
      minOrder,
      scope,
      targets: scope === "ORDER" ? [] : targets,
      ...rest,
    })),
  "flash-sales": z
    .object({
      ...schedule,
      items: z
        .array(z.object({ sku, price: priceField(1), quantity: wholeNumberField(1, 100_000) }))
        .min(1, "Thêm ít nhất một sản phẩm"),
    })
    .refine(endsLater.check, endsLater.message)
    .transform(({ items, ...rest }) => ({ schedule: rest, items })),
  combos: z
    .object({
      ...schedule,
      discount: priceField(1),
      items: z
        .array(z.object({ sku, quantity: wholeNumberField(1, 99) }))
        .min(1, "Thêm ít nhất một sản phẩm"),
    })
    .refine(endsLater.check, endsLater.message)
    .transform(({ items, discount, ...rest }) => ({ schedule: rest, discount, items })),
};

export const promotionSchema = (kind: Kind) =>
  formValues.transform((values, context): PromotionBody => {
    const parsed = BODIES[kind].safeParse(values);
    if (parsed.success) {
      return parsed.data;
    }
    for (const { path, message } of parsed.error.issues) {
      context.addIssue({ code: "custom", path, message });
    }
    return z.NEVER;
  });
