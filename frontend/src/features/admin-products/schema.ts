import { z } from "zod";
import { slugField, textField, wholeNumberField } from "@/lib/fields";
import { fromLocalInput } from "@/lib/format";
import type { Spec } from "./api";

export const productSchema = z.object({
  name: textField("Nhập tên sản phẩm", 200),
  slug: slugField(200),
  categoryId: z.string().min(1, "Chọn danh mục").transform(Number),
  brandId: z.string().min(1, "Chọn thương hiệu").transform(Number),
  description: z.string().trim().max(20_000, "Tối đa 20.000 ký tự"),
  warrantyMonths: wholeNumberField(0, 120),
  warrantyPolicy: z.string().trim().max(2000, "Tối đa 2.000 ký tự"),
  active: z.boolean(),
});

const MAX_PRICE = 100_000_000_000;
const digits = (text: string) => Number(text.replace(/[.\s]/g, ""));
const priceText = z
  .string()
  .trim()
  .regex(/^(?:\d+|\d{1,3}(?:[. ]\d{3})+)$/, "Nhập số tiền, ví dụ 1.500.000")
  .transform(digits)
  .refine((price) => price > 0 && price <= MAX_PRICE, "Số tiền từ 1 đồng đến 100 tỷ");
const optionalDate = z.string().transform((value) => (value ? fromLocalInput(value) : undefined));

type SpecInput = string | string[] | undefined | null;
export type SpecInputs = Record<string, SpecInput>;

export function specInputs(specs: Spec[], values: Record<string, unknown> = {}): SpecInputs {
  return Object.fromEntries(
    specs.map(({ code, type }) => {
      const value = values[code];
      if (type === "MULTI_CHOICE") {
        return [code, Array.isArray(value) ? value.map(String) : []];
      }
      const text = value === undefined || value === null ? "" : String(value);
      return [code, type === "NUMBER" ? text.replace(".", ",") : text];
    }),
  );
}

function readSpec(type: Spec["type"], input: SpecInput): unknown {
  if (input === undefined || input === null || input.length === 0) {
    return undefined;
  }
  if (type === "BOOLEAN") {
    return input === "true";
  }
  return type === "NUMBER" ? Number(String(input).trim().replace(",", ".")) : input;
}

const NUMBER = /^\s*(?:\d+(?:,\d+)?|\d+\.\d{1,2})\s*$/;

export function variantSchema(specs: Spec[]) {
  return z.object({
    sku: z
      .string()
      .trim()
      .regex(
        /^[A-Za-z0-9][A-Za-z0-9._-]{0,49}$/,
        "Chỉ gồm chữ không dấu, số, dấu chấm, gạch ngang và gạch dưới",
      ),
    name: z.string().trim().max(100, "Tối đa 100 ký tự"),
    listPrice: priceText,
    salePrice: z
      .literal("")
      .transform(() => undefined)
      .or(priceText),
    saleFrom: optionalDate,
    saleUntil: optionalDate,
    position: wholeNumberField(0, 9999),
    active: z.boolean(),
    specs: z.custom<SpecInputs>().transform((inputs, context) => {
      const values: Record<string, unknown> = {};
      for (const { code, type } of specs) {
        const input = inputs[code];
        if (type === "NUMBER" && input && !NUMBER.test(String(input))) {
          context.addIssue({
            code: "custom",
            path: [code],
            message: "Nhập số, không dùng dấu ngăn hàng nghìn",
          });
          continue;
        }
        const value = readSpec(type, input);
        if (value !== undefined) {
          values[code] = value;
        }
      }
      return values;
    }),
  });
}
