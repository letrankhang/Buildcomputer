import { z } from "zod";
import { textField } from "@/lib/fields";
import type { SpecType } from "./api";

export const SPEC_TYPES: Record<SpecType, string> = {
  NUMBER: "Số",
  BOOLEAN: "Có hoặc không",
  CHOICE: "Chọn một",
  MULTI_CHOICE: "Chọn nhiều",
  TEXT: "Chữ tự do",
};

export const hasOptions = (type: string) => type === "CHOICE" || type === "MULTI_CHOICE";

const slug = z
  .string()
  .trim()
  .max(120, "Tối đa 120 ký tự")
  .regex(/^(?:[a-z0-9]+(?:-[a-z0-9]+)*)?$/, "Chỉ gồm chữ thường không dấu, số và dấu gạch ngang");
const position = z
  .string()
  .regex(/^\d{1,4}$/, "Nhập số từ 0 đến 9999")
  .transform(Number);

export const categorySchema = z.object({
  name: textField("Nhập tên danh mục", 100),
  slug,
  parentId: z.string().transform((id) => (id ? Number(id) : undefined)),
  position,
  active: z.boolean(),
});

export const brandSchema = z.object({
  name: textField("Nhập tên thương hiệu", 100),
  slug,
  active: z.boolean(),
});

export const specSchema = z
  .object({
    label: textField("Nhập tên thông số", 100),
    code: z
      .string()
      .trim()
      .regex(
        /^[a-z][a-z0-9_]{0,39}$/,
        "Bắt đầu bằng chữ thường, chỉ gồm chữ thường, số và dấu gạch dưới",
      ),
    type: z.enum(Object.keys(SPEC_TYPES) as SpecType[]),
    unit: z.string().trim().max(16, "Tối đa 16 ký tự"),
    options: z.string().transform((text) =>
      text
        .split("\n")
        .map((line) => line.trim())
        .filter(Boolean),
    ),
    required: z.boolean(),
    filterable: z.boolean(),
    position,
  })
  .refine(({ type, options }) => !hasOptions(type) || options.length > 0, {
    path: ["options"],
    message: "Nhập ít nhất một giá trị",
  })
  .refine(({ type, filterable }) => type !== "TEXT" || !filterable, {
    path: ["type"],
    message: "Chữ tự do không dùng để lọc được",
  });
